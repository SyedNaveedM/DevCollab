package com.devcollab.service;

import com.devcollab.dto.request.ProjectRequest;
import com.devcollab.dto.response.ProjectResponse;
import com.devcollab.entity.Project;
import com.devcollab.entity.ProjectMember;
import com.devcollab.entity.User;
import com.devcollab.exception.ForbiddenException;
import com.devcollab.exception.ResourceNotFoundException;
import com.devcollab.repository.ProjectMemberRepository;
import com.devcollab.repository.ProjectRepository;
import com.devcollab.repository.TaskRepository;
import com.devcollab.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final UserRepository userRepository;
    private final TaskRepository taskRepository;
    private final ActivityService activityService;

    @Transactional(readOnly = true)
    public List<ProjectResponse> getUserProjects(Long userId) {
        return projectRepository.findAllByUserId(userId)
                .stream()
                .map(p -> mapToResponse(p, userId))
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public ProjectResponse getProject(Long projectId, Long userId) {
        Project project = findProject(projectId);
        ensureMember(projectId, userId);
        return mapToResponse(project, userId);
    }

    @Transactional
    public ProjectResponse createProject(ProjectRequest request, Long userId) {
        User owner = findUser(userId);

        Project project = Project.builder()
                .name(request.getName())
                .description(request.getDescription())
                .status(Project.ProjectStatus.ACTIVE)
                .owner(owner)
                .build();

        projectRepository.save(project);

        // Add owner as OWNER member
        ProjectMember ownerMember = ProjectMember.builder()
                .user(owner)
                .project(project)
                .role(ProjectMember.MemberRole.OWNER)
                .build();
        projectMemberRepository.save(ownerMember);

        activityService.log("CREATED", "PROJECT", project.getId(), project.getName(), owner, project);
        return mapToResponse(project, userId);
    }

    @Transactional
    public ProjectResponse updateProject(Long projectId, ProjectRequest request, Long userId) {
        Project project = findProject(projectId);
        ensureOwnerOrAdmin(project, userId);

        project.setName(request.getName());
        if (request.getDescription() != null) project.setDescription(request.getDescription());
        if (request.getStatus() != null) {
            project.setStatus(Project.ProjectStatus.valueOf(request.getStatus().toUpperCase()));
        }

        projectRepository.save(project);
        activityService.log("UPDATED", "PROJECT", project.getId(), project.getName(), findUser(userId), project);
        return mapToResponse(project, userId);
    }

    @Transactional
    public void deleteProject(Long projectId, Long userId) {
        Project project = findProject(projectId);
        ensureOwnerOrAdmin(project, userId);
        projectRepository.delete(project);
    }

    @Transactional(readOnly = true)
    public List<ProjectResponse.ProjectMemberResponse> getMembers(Long projectId, Long userId) {
        ensureMember(projectId, userId);
        return projectMemberRepository.findByProjectId(projectId).stream()
                .map(m -> ProjectResponse.ProjectMemberResponse.builder()
                        .id(m.getId())
                        .user(AuthService.mapToUserResponse(m.getUser()))
                        .role(m.getRole().name())
                        .joinedAt(m.getJoinedAt())
                        .build())
                .collect(Collectors.toList());
    }

    @Transactional
    public ProjectResponse inviteMember(Long projectId, String email, Long requestingUserId) {
        Project project = findProject(projectId);
        ensureOwnerOrAdmin(project, requestingUserId);

        User targetUser = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("No user found with email: " + email));

        if (projectMemberRepository.existsByUserIdAndProjectId(targetUser.getId(), projectId)) {
            throw new com.devcollab.exception.BadRequestException("User is already a member of this project");
        }

        ProjectMember member = ProjectMember.builder()
                .user(targetUser)
                .project(project)
                .role(ProjectMember.MemberRole.MEMBER)
                .build();
        projectMemberRepository.save(member);
        activityService.log("UPDATED", "PROJECT", project.getId(),
                project.getName() + " (invited " + targetUser.getEmail() + ")",
                findUser(requestingUserId), project);
        // Re-fetch so the new member is included in the members collection
        Project fresh = findProject(projectId);
        return mapToResponse(fresh, requestingUserId);
    }

    @Transactional
    public void removeMember(Long projectId, Long targetUserId, Long requestingUserId) {
        Project project = findProject(projectId);
        ensureOwnerOrAdmin(project, requestingUserId);
        if (project.getOwner().getId().equals(targetUserId)) {
            throw new com.devcollab.exception.BadRequestException("Cannot remove the project owner");
        }
        projectMemberRepository.deleteByUserIdAndProjectId(targetUserId, projectId);
    }

    private void ensureMember(Long projectId, Long userId) {
        if (!projectRepository.isMember(projectId, userId)) {
            User user = findUser(userId);
            if (!user.getRole().equals(User.UserRole.ADMIN)) {
                throw new ForbiddenException("You are not a member of this project");
            }
        }
    }

    private void ensureOwnerOrAdmin(Project project, Long userId) {
        User user = findUser(userId);
        if (user.getRole().equals(User.UserRole.ADMIN)) return;
        if (!project.getOwner().getId().equals(userId)) {
            ProjectMember member = projectMemberRepository.findByUserIdAndProjectId(userId, project.getId())
                    .orElseThrow(() -> new ForbiddenException("Access denied"));
            if (!member.getRole().equals(ProjectMember.MemberRole.OWNER)) {
                throw new ForbiddenException("Only the project owner can perform this action");
            }
        }
    }

    private Project findProject(Long id) {
        return projectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found with id: " + id));
    }

    private User findUser(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
    }

    private ProjectResponse mapToResponse(Project project, Long currentUserId) {
        long taskCount = taskRepository.countByProjectId(project.getId());
        long completedTaskCount = taskRepository.countByProjectIdAndStatus(project.getId(),
                com.devcollab.entity.Task.TaskStatus.DONE);

        List<ProjectResponse.ProjectMemberResponse> memberResponses = project.getMembers().stream()
                .map(m -> ProjectResponse.ProjectMemberResponse.builder()
                        .id(m.getId())
                        .user(AuthService.mapToUserResponse(m.getUser()))
                        .role(m.getRole().name())
                        .joinedAt(m.getJoinedAt())
                        .build())
                .collect(Collectors.toList());

        return ProjectResponse.builder()
                .id(project.getId())
                .name(project.getName())
                .description(project.getDescription())
                .status(project.getStatus().name())
                .owner(AuthService.mapToUserResponse(project.getOwner()))
                .members(memberResponses)
                .taskCount(taskCount)
                .completedTaskCount(completedTaskCount)
                .createdAt(project.getCreatedAt())
                .updatedAt(project.getUpdatedAt())
                .build();
    }
}

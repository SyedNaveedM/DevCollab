package com.devcollab.service;

import com.devcollab.entity.User;
import com.devcollab.exception.ForbiddenException;
import com.devcollab.exception.ResourceNotFoundException;
import com.devcollab.repository.ProjectRepository;
import com.devcollab.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ProjectAccessService {

    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;

    // Lets project members and platform admins through; everyone else gets a 403.
    @Transactional(readOnly = true)
    public void ensureMember(Long projectId, Long userId) {
        if (projectRepository.isMember(projectId, userId)) {
            return;
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));
        if (user.getRole() != User.UserRole.ADMIN) {
            throw new ForbiddenException("You are not a member of this project");
        }
    }
}

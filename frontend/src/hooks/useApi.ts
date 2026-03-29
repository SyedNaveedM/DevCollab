import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { projectsApi, tasksApi, commentsApi, activityApi, aiApi } from '../api'
import type { ProjectRequest, TaskRequest } from '../types'
import toast from 'react-hot-toast'

// ─── Projects ───────────────────────────────────────────────────────
export const useProjects = () =>
  useQuery({
    queryKey: ['projects'],
    queryFn: projectsApi.getAll,
  })

export const useProject = (id: number) =>
  useQuery({
    queryKey: ['projects', id],
    queryFn: () => projectsApi.getOne(id),
    enabled: !!id,
  })

export const useCreateProject = () => {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (data: ProjectRequest) => projectsApi.create(data),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['projects'] })
      toast.success('Project created!')
    },
    onError: () => toast.error('Failed to create project'),
  })
}

export const useUpdateProject = (id: number) => {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (data: ProjectRequest) => projectsApi.update(id, data),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['projects'] })
      toast.success('Project updated!')
    },
    onError: () => toast.error('Failed to update project'),
  })
}

export const useDeleteProject = () => {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (id: number) => projectsApi.delete(id),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['projects'] })
      toast.success('Project deleted')
    },
    onError: () => toast.error('Failed to delete project'),
  })
}

// ─── Members ─────────────────────────────────────────────────────────
export const useProjectMembers = (projectId: number) =>
  useQuery({
    queryKey: ['members', projectId],
    queryFn: () => projectsApi.getMembers(projectId),
    enabled: !!projectId,
  })

export const useInviteMember = (projectId: number) => {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (email: string) => projectsApi.inviteMember(projectId, email),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['members', projectId] })
      qc.invalidateQueries({ queryKey: ['projects', projectId] })
      qc.invalidateQueries({ queryKey: ['projects'] })
      toast.success('Member invited!')
    },
    onError: (err: { response?: { data?: { message?: string } } }) => {
      const msg = err?.response?.data?.message ?? 'Failed to invite member'
      toast.error(msg)
    },
  })
}

export const useRemoveMember = (projectId: number) => {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (userId: number) => projectsApi.removeMember(projectId, userId),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['members', projectId] })
      qc.invalidateQueries({ queryKey: ['projects', projectId] })
      qc.invalidateQueries({ queryKey: ['projects'] })
      toast.success('Member removed')
    },
    onError: () => toast.error('Failed to remove member'),
  })
}

// ─── Tasks ──────────────────────────────────────────────────────────
export const useTasks = (projectId: number) =>
  useQuery({
    queryKey: ['tasks', projectId],
    queryFn: () => tasksApi.getAll(projectId),
    enabled: !!projectId,
  })

export const useTask = (projectId: number, taskId: number) =>
  useQuery({
    queryKey: ['tasks', projectId, taskId],
    queryFn: () => tasksApi.getOne(projectId, taskId),
    enabled: !!taskId,
  })

export const useCreateTask = (projectId: number) => {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (data: TaskRequest) => tasksApi.create(projectId, data),
    onSuccess: () => {
      // Refetch tasks list so Kanban/List views update immediately
      qc.invalidateQueries({ queryKey: ['tasks', projectId] })
      // Refetch project detail (taskCount, completedTaskCount → progress %)
      qc.invalidateQueries({ queryKey: ['projects', projectId] })
      // Refetch projects list so Dashboard stat cards stay in sync
      qc.invalidateQueries({ queryKey: ['projects'] })
      toast.success('Task created!')
    },
    onError: () => toast.error('Failed to create task'),
  })
}

export const useUpdateTask = (projectId: number) => {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: ({ taskId, data }: { taskId: number; data: TaskRequest }) =>
      tasksApi.update(projectId, taskId, data),
    onSuccess: () => {
      // Task status change (e.g. → DONE) affects completedTaskCount
      qc.invalidateQueries({ queryKey: ['tasks', projectId] })
      qc.invalidateQueries({ queryKey: ['projects', projectId] })
      qc.invalidateQueries({ queryKey: ['projects'] })
    },
    onError: () => toast.error('Failed to update task'),
  })
}

export const useDeleteTask = (projectId: number) => {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (taskId: number) => tasksApi.delete(projectId, taskId),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['tasks', projectId] })
      qc.invalidateQueries({ queryKey: ['projects', projectId] })
      qc.invalidateQueries({ queryKey: ['projects'] })
      toast.success('Task deleted')
    },
    onError: () => toast.error('Failed to delete task'),
  })
}

// ─── Comments ───────────────────────────────────────────────────────
export const useComments = (taskId: number) =>
  useQuery({
    queryKey: ['comments', taskId],
    queryFn: () => commentsApi.getAll(taskId),
    enabled: !!taskId,
  })

export const useAddComment = (taskId: number) => {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (content: string) => commentsApi.create(taskId, content),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['comments', taskId] }),
    onError: () => toast.error('Failed to add comment'),
  })
}

// ─── Activity ───────────────────────────────────────────────────────
export const useActivity = (projectId: number) =>
  useQuery({
    queryKey: ['activity', projectId],
    queryFn: () => activityApi.get(projectId),
    enabled: !!projectId,
  })

// ─── AI ─────────────────────────────────────────────────────────────
export const useSuggestTasks = () =>
  useMutation({
    mutationFn: ({ projectName, projectDescription, existingTasks }: {
      projectName: string
      projectDescription: string
      existingTasks: string[]
    }) => aiApi.suggestTasks(projectName, projectDescription, existingTasks),
    onError: () => toast.error('AI service unavailable'),
  })

export const useReviewCode = () =>
  useMutation({
    mutationFn: ({ code, language }: { code: string; language: string }) =>
      aiApi.reviewCode(code, language),
    onError: () => toast.error('AI service unavailable'),
  })

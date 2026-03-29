import api from './axios'
import type {
  AuthResponse, LoginRequest, RegisterRequest,
  Project, ProjectRequest, ProjectMember,
  Task, TaskRequest,
  Comment,
  Activity,
  Page,
} from '../types'

// ─── Auth ───────────────────────────────────────────────────────────
export const authApi = {
  login: (data: LoginRequest) =>
    api.post<AuthResponse>('/auth/login', data).then((r) => r.data),

  register: (data: RegisterRequest) =>
    api.post<AuthResponse>('/auth/register', data).then((r) => r.data),

  refresh: (refreshToken: string) =>
    api.post<AuthResponse>('/auth/refresh', { refreshToken }).then((r) => r.data),

  logout: (refreshToken: string) =>
    api.post('/auth/logout', { refreshToken }),
}

// ─── Projects ───────────────────────────────────────────────────────
export const projectsApi = {
  getAll: () =>
    api.get<Project[]>('/projects').then((r) => r.data),

  getOne: (id: number) =>
    api.get<Project>(`/projects/${id}`).then((r) => r.data),

  create: (data: ProjectRequest) =>
    api.post<Project>('/projects', data).then((r) => r.data),

  update: (id: number, data: ProjectRequest) =>
    api.put<Project>(`/projects/${id}`, data).then((r) => r.data),

  delete: (id: number) =>
    api.delete(`/projects/${id}`),

  getMembers: (projectId: number) =>
    api.get<ProjectMember[]>(`/projects/${projectId}/members`).then((r) => r.data),

  inviteMember: (projectId: number, email: string) =>
    api.post<Project>(`/projects/${projectId}/invite`, { email }).then((r) => r.data),

  removeMember: (projectId: number, userId: number) =>
    api.delete(`/projects/${projectId}/members/${userId}`),
}

// ─── Tasks ──────────────────────────────────────────────────────────
export const tasksApi = {
  getAll: (projectId: number) =>
    api.get<Task[]>(`/projects/${projectId}/tasks`).then((r) => r.data),

  getPaged: (
    projectId: number,
    params: { status?: string; priority?: string; assigneeId?: number; page?: number; size?: number }
  ) =>
    api.get<Page<Task>>(`/projects/${projectId}/tasks/paged`, { params }).then((r) => r.data),

  getOne: (projectId: number, taskId: number) =>
    api.get<Task>(`/projects/${projectId}/tasks/${taskId}`).then((r) => r.data),

  create: (projectId: number, data: TaskRequest) =>
    api.post<Task>(`/projects/${projectId}/tasks`, data).then((r) => r.data),

  update: (projectId: number, taskId: number, data: TaskRequest) =>
    api.put<Task>(`/projects/${projectId}/tasks/${taskId}`, data).then((r) => r.data),

  delete: (projectId: number, taskId: number) =>
    api.delete(`/projects/${projectId}/tasks/${taskId}`),
}

// ─── Comments ───────────────────────────────────────────────────────
export const commentsApi = {
  getAll: (taskId: number) =>
    api.get<Comment[]>(`/tasks/${taskId}/comments`).then((r) => r.data),

  create: (taskId: number, content: string) =>
    api.post<Comment>(`/tasks/${taskId}/comments`, { content }).then((r) => r.data),

  update: (taskId: number, commentId: number, content: string) =>
    api.put<Comment>(`/tasks/${taskId}/comments/${commentId}`, { content }).then((r) => r.data),

  delete: (taskId: number, commentId: number) =>
    api.delete(`/tasks/${taskId}/comments/${commentId}`),
}

// ─── Activity ───────────────────────────────────────────────────────
export const activityApi = {
  get: (projectId: number, page = 0, size = 20) =>
    api.get<Page<Activity>>(`/projects/${projectId}/activity`, { params: { page, size } }).then((r) => r.data),
}

// ─── AI ─────────────────────────────────────────────────────────────
export const aiApi = {
  suggestTasks: (projectName: string, projectDescription: string, existingTasks: string[]) =>
    api.post<{ result: string }>('/ai/suggest-tasks', {
      projectName,
      projectDescription,
      existingTasks,
    }).then((r) => r.data),

  reviewCode: (code: string, language: string) =>
    api.post<{ result: string }>('/ai/review-code', { code, language }).then((r) => r.data),
}

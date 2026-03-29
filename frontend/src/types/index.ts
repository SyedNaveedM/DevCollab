// User types
export interface User {
  id: number
  name: string
  email: string
  role: 'ADMIN' | 'MEMBER'
  avatarUrl?: string
  bio?: string
  createdAt: string
}

// Auth types
export interface AuthResponse {
  accessToken: string
  refreshToken: string
  tokenType: string
  expiresIn: number
  user: User
}

export interface LoginRequest {
  email: string
  password: string
}

export interface RegisterRequest {
  name: string
  email: string
  password: string
}

// Project types
export type ProjectStatus = 'ACTIVE' | 'ARCHIVED' | 'COMPLETED'
export type MemberRole = 'OWNER' | 'MEMBER' | 'VIEWER'

export interface ProjectMember {
  id: number
  user: User
  role: MemberRole
  joinedAt: string
}

export interface Project {
  id: number
  name: string
  description?: string
  status: ProjectStatus
  owner: User
  members: ProjectMember[]
  taskCount: number
  completedTaskCount: number
  createdAt: string
  updatedAt: string
}

export interface ProjectRequest {
  name: string
  description?: string
  status?: string
}

// Task types
export type TaskStatus = 'TODO' | 'IN_PROGRESS' | 'IN_REVIEW' | 'DONE'
export type TaskPriority = 'LOW' | 'MEDIUM' | 'HIGH' | 'URGENT'

export interface Task {
  id: number
  title: string
  description?: string
  status: TaskStatus
  priority: TaskPriority
  position: number
  dueDate?: string
  assignee?: User
  reporter?: User
  projectId: number
  projectName: string
  commentCount: number
  createdAt: string
  updatedAt: string
}

export interface TaskRequest {
  title: string
  description?: string
  status?: string
  priority?: string
  assigneeId?: number
  dueDate?: string
  position?: number
}

// Comment types
export interface Comment {
  id: number
  content: string
  author: User
  taskId: number
  createdAt: string
  updatedAt: string
}

// Activity types
export interface Activity {
  id: number
  action: string
  entityType: string
  entityId: number
  entityName: string
  details?: string
  actor?: User
  createdAt: string
}

// WebSocket Chat types
export type MessageType = 'CHAT' | 'JOIN' | 'LEAVE' | 'TYPING'

export interface ChatMessage {
  type: MessageType
  content: string
  senderId: number
  senderName: string
  senderAvatar?: string
  projectId: number
  timestamp: string
}

// Pagination
export interface Page<T> {
  content: T[]
  totalElements: number
  totalPages: number
  size: number
  number: number
}

// AI types
export interface TaskSuggestion {
  title: string
  description: string
  priority: TaskPriority
  estimatedHours: number
}

export interface TaskSuggestions {
  suggestions: TaskSuggestion[]
}

export interface CodeIssue {
  severity: 'HIGH' | 'MEDIUM' | 'LOW'
  type: string
  description: string
  suggestion: string
}

export interface CodeReview {
  summary: string
  score: number
  issues: CodeIssue[]
  strengths: string[]
  recommendations: string[]
}

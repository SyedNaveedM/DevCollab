import { APIRequestContext, APIResponse } from '@playwright/test';
import { NewUser } from '../utils/testData';

export interface AuthResponse {
  accessToken: string;
  refreshToken: string;
  tokenType: string;
  expiresIn: number;
  user: { id: number; name: string; email: string; role: string; createdAt: string };
}

export interface TaskInput {
  title: string;
  description?: string;
  status?: string;
  priority?: string;
  assigneeId?: number;
  dueDate?: string;
  position?: number;
}

export class Api {
  constructor(private request: APIRequestContext, private token?: string) {}

  as(token: string) {
    return new Api(this.request, token);
  }

  private options(data?: unknown) {
    const headers: Record<string, string> = this.token ? { Authorization: `Bearer ${this.token}` } : {};
    return { headers, data };
  }

  get(path: string) {
    return this.request.get(`/api${path}`, this.options());
  }

  post(path: string, data?: unknown) {
    return this.request.post(`/api${path}`, this.options(data));
  }

  put(path: string, data?: unknown) {
    return this.request.put(`/api${path}`, this.options(data));
  }

  delete(path: string) {
    return this.request.delete(`/api${path}`, this.options());
  }

  register(user: NewUser): Promise<AuthResponse> {
    return this.json(this.post('/auth/register', user));
  }

  login(email: string, password: string): Promise<AuthResponse> {
    return this.json(this.post('/auth/login', { email, password }));
  }

  createProject(data: { name: string; description?: string }) {
    return this.json(this.post('/projects', data));
  }

  createTask(projectId: number, data: TaskInput) {
    return this.json(this.post(`/projects/${projectId}/tasks`, data));
  }

  invite(projectId: number, email: string) {
    return this.json(this.post(`/projects/${projectId}/invite`, { email }));
  }

  addComment(taskId: number, content: string) {
    return this.json(this.post(`/tasks/${taskId}/comments`, { content }));
  }

  // Setup calls should fail loudly; tests that expect errors use get/post/put/delete directly.
  private async json(pending: Promise<APIResponse>) {
    const res = await pending;
    if (!res.ok()) {
      throw new Error(`${res.url()} returned ${res.status()}: ${await res.text()}`);
    }
    return res.json();
  }
}

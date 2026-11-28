import { randomUUID } from 'node:crypto';

export interface NewUser {
  name: string;
  email: string;
  password: string;
}

export const uniqueId = () => randomUUID().slice(0, 8);

export function newUser(overrides: Partial<NewUser> = {}): NewUser {
  const id = uniqueId();
  return {
    name: `Test User ${id}`,
    email: `e2e.${id}@test.io`,
    password: 'Passw0rd!',
    ...overrides,
  };
}

export function newProject(overrides: { name?: string; description?: string } = {}) {
  const id = uniqueId();
  return {
    name: `Project ${id}`,
    description: `Description for project ${id}`,
    ...overrides,
  };
}

export const newTaskTitle = () => `Task ${uniqueId()}`;

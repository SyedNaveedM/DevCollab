import { test as base, expect, Page } from '@playwright/test';
import { Api, AuthResponse } from './api';
import { Db } from './db';
import { newUser, NewUser } from '../utils/testData';

export type TestUser = NewUser & { auth: AuthResponse; id: number };

type TestFixtures = {
  api: Api;
  user: TestUser;
  loggedInPage: Page;
};

type WorkerFixtures = {
  db: Db;
};

export const test = base.extend<TestFixtures, WorkerFixtures>({
  db: [
    async ({}, use) => {
      const db = new Db();
      await use(db);
      await db.close();
    },
    { scope: 'worker' },
  ],

  api: async ({ request }, use) => {
    await use(new Api(request));
  },

  user: async ({ api }, use) => {
    const data = newUser();
    const auth = await api.register(data);
    await use({ ...data, auth, id: auth.user.id });
  },

  // A page that opens already signed in as `user`, the same way the app stores a login.
  loggedInPage: async ({ browser, baseURL, user }, use) => {
    const { accessToken, refreshToken, user: profile } = user.auth;
    const context = await browser.newContext({
      storageState: {
        cookies: [],
        origins: [
          {
            origin: baseURL!,
            localStorage: [
              { name: 'devcollab_auth', value: JSON.stringify({ user: profile, accessToken, refreshToken }) },
            ],
          },
        ],
      },
    });
    const page = await context.newPage();
    await use(page);
    await context.close();
  },
});

export { expect };

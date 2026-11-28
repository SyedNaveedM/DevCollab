import { Pool, QueryResultRow } from 'pg';

export class Db {
  private pool = new Pool({
    host: process.env.E2E_DB_HOST ?? 'localhost',
    port: Number(process.env.E2E_DB_PORT ?? 55432),
    user: process.env.E2E_DB_USER ?? 'devcollab',
    password: process.env.E2E_DB_PASSWORD ?? 'devcollab123',
    database: process.env.E2E_DB_NAME ?? 'devcollab',
    max: 2,
  });

  async query<T extends QueryResultRow = QueryResultRow>(sql: string, params: unknown[] = []): Promise<T[]> {
    const result = await this.pool.query<T>(sql, params);
    return result.rows;
  }

  async one<T extends QueryResultRow = QueryResultRow>(sql: string, params: unknown[] = []): Promise<T | undefined> {
    const rows = await this.query<T>(sql, params);
    return rows[0];
  }

  userByEmail(email: string) {
    return this.one('SELECT * FROM users WHERE email = $1', [email]);
  }

  projectById(id: number) {
    return this.one('SELECT * FROM projects WHERE id = $1', [id]);
  }

  taskById(id: number) {
    return this.one('SELECT * FROM tasks WHERE id = $1', [id]);
  }

  membersOf(projectId: number) {
    return this.query(
      `SELECT pm.role, u.id AS user_id, u.email
         FROM project_members pm JOIN users u ON u.id = pm.user_id
        WHERE pm.project_id = $1`,
      [projectId],
    );
  }

  commentsOf(taskId: number) {
    return this.query('SELECT * FROM comments WHERE task_id = $1 ORDER BY created_at', [taskId]);
  }

  activityOf(projectId: number) {
    return this.query('SELECT * FROM activity_logs WHERE project_id = $1 ORDER BY created_at DESC', [projectId]);
  }

  close() {
    return this.pool.end();
  }
}

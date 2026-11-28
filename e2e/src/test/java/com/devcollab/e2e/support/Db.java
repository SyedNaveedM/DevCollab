package com.devcollab.e2e.support;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class Db implements AutoCloseable {

    private final Connection connection;

    public Db() {
        try {
            connection = DriverManager.getConnection(Config.DB_URL, Config.DB_USER, Config.DB_PASSWORD);
        } catch (SQLException e) {
            throw new IllegalStateException("Cannot connect to " + Config.DB_URL + ". Is the test stack running?", e);
        }
    }

    public List<Map<String, Object>> query(String sql, Object... params) {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                statement.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = statement.executeQuery()) {
                ResultSetMetaData meta = rs.getMetaData();
                List<Map<String, Object>> rows = new ArrayList<>();
                while (rs.next()) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    for (int col = 1; col <= meta.getColumnCount(); col++) {
                        row.put(meta.getColumnLabel(col), rs.getObject(col));
                    }
                    rows.add(row);
                }
                return rows;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Query failed: " + sql, e);
        }
    }

    public int execute(String sql, Object... params) {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                statement.setObject(i + 1, params[i]);
            }
            return statement.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Statement failed: " + sql, e);
        }
    }

    public Optional<Map<String, Object>> one(String sql, Object... params) {
        return query(sql, params).stream().findFirst();
    }

    public long count(String sql, Object... params) {
        return ((Number) one(sql, params).orElseThrow().values().iterator().next()).longValue();
    }

    // Some rows (activity logs) are written asynchronously, so poll for up to 10 seconds and return the last count.
    public long awaitCount(long expected, String sql, Object... params) {
        long deadline = System.currentTimeMillis() + 10_000;
        long actual = count(sql, params);
        while (actual < expected && System.currentTimeMillis() < deadline) {
            try {
                Thread.sleep(200);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
            actual = count(sql, params);
        }
        return actual;
    }

    public Optional<Map<String, Object>> userByEmail(String email) {
        return one("SELECT * FROM users WHERE email = ?", email);
    }

    public Optional<Map<String, Object>> projectById(long id) {
        return one("SELECT * FROM projects WHERE id = ?", id);
    }

    public Optional<Map<String, Object>> taskById(long id) {
        return one("SELECT * FROM tasks WHERE id = ?", id);
    }

    public List<Map<String, Object>> membersOf(long projectId) {
        return query("""
                SELECT pm.role, u.id AS user_id, u.email
                  FROM project_members pm JOIN users u ON u.id = pm.user_id
                 WHERE pm.project_id = ?
                """, projectId);
    }

    public List<Map<String, Object>> commentsOf(long taskId) {
        return query("SELECT * FROM comments WHERE task_id = ? ORDER BY created_at", taskId);
    }

    public List<Map<String, Object>> activityOf(long projectId) {
        return query("SELECT * FROM activity_logs WHERE project_id = ? ORDER BY created_at DESC", projectId);
    }

    @Override
    public void close() {
        try {
            connection.close();
        } catch (SQLException ignored) {
        }
    }
}

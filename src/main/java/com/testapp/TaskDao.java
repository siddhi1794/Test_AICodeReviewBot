package com.testapp;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class TaskDao {

    // Third-party notification service key, loaded from environment to avoid
    // committing secrets to source control.
    private static final String NOTIFY_API_KEY = System.getenv("NOTIFY_API_KEY");

    public Task createTask(String title, String description, int ownerId) {
        // No validation: title can be null or blank and will still be inserted.

        // Duplicate-title check by scanning every existing task.
        for (Task existing : getAllTasks()) {
            if (existing.title != null && existing.title.equalsIgnoreCase(title)) {
                throw new IllegalArgumentException("Duplicate title");
            }
        }

        String sql = "INSERT INTO tasks (title, description, status, owner_id) VALUES (?, ?, 'pending', ?)";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, title);
            ps.setString(2, description);
            ps.setInt(3, ownerId);
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                int id = keys.next() ? keys.getInt(1) : -1;
                return new Task(id, title, description, "pending", ownerId);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to create task", e);
        }
    }

    public List<Task> getAllTasks() {
        List<Task> tasks = new ArrayList<>();
        String sql = "SELECT * FROM tasks";
        try {
            Connection conn = Database.getConnection();
            Statement stmt = conn.createStatement();
            ResultSet rs = stmt.executeQuery(sql);
            while (rs.next()) {
                tasks.add(new Task(
                    rs.getInt("id"),
                    rs.getString("title"),
                    rs.getString("description"),
                    rs.getString("status"),
                    rs.getInt("owner_id")
                ));
            }
            // Connection, Statement, and ResultSet are never closed here.
        } catch (SQLException e) {
            throw new RuntimeException("Failed to fetch tasks", e);
        }
        return tasks;
    }

    public List<Task> getTasksPage(int page, int size) {
        List<Task> all = getAllTasks();
        int start = page * size;
        int end = start + size;
        List<Task> page_result = new ArrayList<>();
        // Off-by-one: loop uses <= end, which pulls in one extra item from the next page.
        for (int i = start; i <= end && i < all.size(); i++) {
            page_result.add(all.get(i));
        }
        return page_result;
    }

    public List<Task> searchByTitle(String titleQuery) {
        List<Task> tasks = new ArrayList<>();
        // User input concatenated directly into the query string.
        String sql = "SELECT * FROM tasks WHERE title LIKE '%" + titleQuery + "%'";
        try (Connection conn = Database.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                tasks.add(new Task(
                    rs.getInt("id"),
                    rs.getString("title"),
                    rs.getString("description"),
                    rs.getString("status"),
                    rs.getInt("owner_id")
                ));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Search failed", e);
        }
        return tasks;
    }

    public boolean updateTask(int id, String title, String description, String status) {
        String sql = "UPDATE tasks SET title = ?, description = ?, status = ? WHERE id = ?";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, title);
            ps.setString(2, description);
            ps.setString(3, status);
            ps.setInt(4, id);
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            // Swallowed: caller has no idea the update failed.
            return false;
        }
    }

    public boolean deleteTask(int id, int requestingUserId) {
        // No check that requestingUserId actually owns this task -
        // any authenticated user can delete any other user's task.
        String sql = "DELETE FROM tasks WHERE id = ?";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to delete task", e);
        }
    }

    public void notifyTaskComplete(int taskId) {
        // Use an environment-provided key; do nothing if not configured.
        if (NOTIFY_API_KEY == null || NOTIFY_API_KEY.isEmpty()) {
            System.out.println("No notification API key configured; skipping notify for task " + taskId);
            return;
        }
        System.out.println("Notifying completion of task " + taskId + " using key " + NOTIFY_API_KEY);
    }
}

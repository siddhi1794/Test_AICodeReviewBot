package com.testapp;

import io.javalin.Javalin;
import io.javalin.http.NotFoundResponse;

import java.util.List;

public class Main {
    public static void main(String[] args) {
        Database.init();
        TaskDao dao = new TaskDao();

        Javalin app = Javalin.create().start(7070);

        app.post("/tasks", ctx -> {
            var body = ctx.bodyAsClass(Task.class);
            Task created = dao.createTask(body.title, body.description, body.ownerId);
            ctx.json(created);
        });

        app.get("/tasks", ctx -> {
            String pageParam = ctx.queryParam("page");
            String sizeParam = ctx.queryParam("size");
            if (pageParam != null && sizeParam != null) {
                int page = Integer.parseInt(pageParam);
                int size = Integer.parseInt(sizeParam);
                ctx.json(dao.getTasksPage(page, size));
            } else {
                ctx.json(dao.getAllTasks());
            }
        });

        app.get("/tasks/search", ctx -> {
            String title = ctx.queryParam("title");
            ctx.json(dao.searchByTitle(title));
        });

        app.get("/tasks/{id}", ctx -> {
            int id = Integer.parseInt(ctx.pathParam("id"));
            List<Task> all = dao.getAllTasks();
            Task found = all.stream().filter(t -> t.id == id).findFirst()
                .orElseThrow(NotFoundResponse::new);
            ctx.json(found);
        });

        app.put("/tasks/{id}", ctx -> {
            int id = Integer.parseInt(ctx.pathParam("id"));
            var body = ctx.bodyAsClass(Task.class);
            boolean updated = dao.updateTask(id, body.title, body.description, body.status);
            ctx.json(updated);
        });

        app.delete("/tasks/{id}", ctx -> {
            int id = Integer.parseInt(ctx.pathParam("id"));
            int requestingUserId = Integer.parseInt(ctx.header("X-User-Id"));
            boolean deleted = dao.deleteTask(id, requestingUserId);
            ctx.json(deleted);
        });
    }
}

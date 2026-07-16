package com.testapp;

public class Task {
    public int id;
    public String title;
    public String description;
    public String status;
    public int ownerId;

    public Task() {
    }

    public Task(int id, String title, String description, String status, int ownerId) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.status = status;
        this.ownerId = ownerId;
    }
}

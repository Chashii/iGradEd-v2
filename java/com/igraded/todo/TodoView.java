package com.igraded.todo;

public record TodoView(Long id, String title, String detail, boolean done, boolean assigned, boolean overdue) {
}

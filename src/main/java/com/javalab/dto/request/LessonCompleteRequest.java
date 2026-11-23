package com.javalab.dto.request;

public record LessonCompleteRequest(Boolean completed) {
    public boolean resolveCompleted() {
        return completed == null || completed;
    }
}

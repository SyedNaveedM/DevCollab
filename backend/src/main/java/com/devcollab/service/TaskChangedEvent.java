package com.devcollab.service;

// Published inside a task transaction; TaskEventBroadcaster forwards it to WebSocket clients once it commits.
public record TaskChangedEvent(Long projectId, String type, Object payload) {
}

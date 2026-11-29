package com.devcollab.service;

import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
public class TaskEventBroadcaster {

    private final SimpMessagingTemplate messagingTemplate;

    // Clients reload the task list when they get this, so it must only go out once the change is committed;
    // sent earlier, the reload can read the old list. Nothing is sent if the transaction rolls back.
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void broadcast(TaskChangedEvent event) {
        messagingTemplate.convertAndSend("/topic/projects/" + event.projectId(),
                new WebSocketEvent(event.type(), event.payload()));
    }

    public record WebSocketEvent(String type, Object payload) {}
}

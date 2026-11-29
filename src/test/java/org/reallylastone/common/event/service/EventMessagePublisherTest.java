package org.reallylastone.common.event.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.reallylastone.common.event.domain.dto.DataModificationEvent;
import org.reallylastone.common.event.domain.dto.DataModificationEvent.DataModificationAction;
import org.reallylastone.common.event.domain.entity.EventMessage;
import org.reallylastone.leader_election_lib.LeadershipService;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

@ExtendWith(MockitoExtension.class)
class EventMessagePublisherTest {

    @Mock
    private EventMessageService eventMessageService;

    @Mock
    private RabbitTemplate rabbitTemplate;

    @Mock
    private LeadershipService leadershipService;

    private EventMessagePublisher publisher;

    @BeforeEach
    void setUp() {
        publisher = new EventMessagePublisher(eventMessageService, rabbitTemplate, leadershipService);
    }

    @Test
    void publishPending_skipsRelay_whenNotLeader() {
        when(leadershipService.amILeader()).thenReturn(false);

        publisher.publishPending();

        verify(eventMessageService, never()).lockPendingOutbox();
        verifyNoInteractions(rabbitTemplate);
    }

    @Test
    void publishPending_relaysEachPendingMessageAndMarksItProcessed_whenLeader() {
        UUID eventId = UUID.randomUUID();
        Instant occurredAt = Instant.now();
        Map<String, Object> payload = Map.of("id", 1);
        EventMessage message = EventMessage.builder().eventId(eventId).source("auth")
                .entityType("Role").entityId("1").action(DataModificationAction.CREATED)
                .occurredAt(occurredAt).payload(payload).build();
        when(leadershipService.amILeader()).thenReturn(true);
        when(eventMessageService.lockPendingOutbox()).thenReturn(List.of(message));

        publisher.publishPending();

        ArgumentCaptor<DataModificationEvent> eventCaptor =
                ArgumentCaptor.forClass(DataModificationEvent.class);
        verify(rabbitTemplate).convertAndSend(eq(EventMessagePublisher.DATA_MODIFICATION_EXCHANGE),
                eq("auth.Role.created"), eventCaptor.capture());
        DataModificationEvent sent = eventCaptor.getValue();
        assertEquals(eventId, sent.getEventId());
        assertEquals("auth", sent.getSource());
        assertEquals("Role", sent.getEntityType());
        assertEquals("1", sent.getEntityId());
        assertEquals(DataModificationAction.CREATED, sent.getAction());
        assertEquals(occurredAt, sent.getOccurredAt());
        assertEquals(payload, sent.getPayload());
        verify(eventMessageService).markProcessed(message);
    }

    @Test
    void publishPending_doesNotRelayAnything_whenNoOutboxRowsArePending() {
        when(leadershipService.amILeader()).thenReturn(true);
        when(eventMessageService.lockPendingOutbox()).thenReturn(List.of());

        publisher.publishPending();

        verifyNoInteractions(rabbitTemplate);
        verify(eventMessageService, never()).markProcessed(any());
    }
}

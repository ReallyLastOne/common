package org.reallylastone.common.event.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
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
import org.reallylastone.common.event.repository.EventMessageRepository;

@ExtendWith(MockitoExtension.class)
class EventMessageServiceImplTest {

    @Mock
    private EventMessageRepository repository;

    private EventMessageServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new EventMessageServiceImpl(repository, 100);
    }

    @Test
    void recordOutbox_savesOutboxRowWithGivenFields_whenOccurredAtIsProvided() {
        Instant occurredAt = Instant.parse("2026-01-01T00:00:00Z");
        Map<String, Object> payload = Map.of("id", 1);
        when(repository.saveAndFlush(any(EventMessage.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        EventMessage result = service.recordOutbox("auth", "Role", "1",
                DataModificationAction.CREATED, payload, occurredAt);

        ArgumentCaptor<EventMessage> captor = ArgumentCaptor.forClass(EventMessage.class);
        verify(repository).saveAndFlush(captor.capture());
        EventMessage saved = captor.getValue();
        assertEquals("auth", saved.getSource());
        assertEquals("Role", saved.getEntityType());
        assertEquals("1", saved.getEntityId());
        assertEquals(DataModificationAction.CREATED, saved.getAction());
        assertEquals(payload, saved.getPayload());
        assertFalse(saved.isIncoming());
        assertNotNull(saved.getEventId());
        assertEquals(occurredAt, saved.getOccurredAt());
        assertNotNull(saved.getCreatedAt());
        assertSame(saved, result);
    }

    @Test
    void recordOutbox_setsOccurredAtToNow_whenOccurredAtIsNull() {
        when(repository.saveAndFlush(any(EventMessage.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        EventMessage result = service.recordOutbox("auth", "Role", "1",
                DataModificationAction.UPDATED, Map.of(), null);

        assertEquals(result.getCreatedAt(), result.getOccurredAt());
    }

    @Test
    void registerInbox_returnsTrue_whenInsertSucceeds() {
        DataModificationEvent event = DataModificationEvent.builder().eventId(UUID.randomUUID())
                .source("auth").entityType("Role").entityId("1")
                .action(DataModificationAction.CREATED).occurredAt(Instant.now()).build();
        when(repository.insertInboxIfAbsent(event.getEventId(), event.getSource(),
                event.getEntityType(), event.getEntityId(), event.getAction().name(),
                event.getOccurredAt())).thenReturn(1);

        assertTrue(service.registerInbox(event));
    }

    @Test
    void registerInbox_returnsFalse_whenAlreadyRegistered() {
        DataModificationEvent event = DataModificationEvent.builder().eventId(UUID.randomUUID())
                .source("auth").entityType("Role").entityId("1")
                .action(DataModificationAction.CREATED).occurredAt(Instant.now()).build();
        when(repository.insertInboxIfAbsent(event.getEventId(), event.getSource(),
                event.getEntityType(), event.getEntityId(), event.getAction().name(),
                event.getOccurredAt())).thenReturn(0);

        assertFalse(service.registerInbox(event));
    }

    @Test
    void lockPendingOutbox_returnsRepositoryResultForTheConfiguredBatchSize() {
        List<EventMessage> pending = List.of(EventMessage.builder().build());
        when(repository.lockPendingOutbox(100)).thenReturn(pending);

        assertSame(pending, service.lockPendingOutbox());
    }

    @Test
    void markProcessed_setsProcessedAtOnTheMessage() {
        EventMessage message = EventMessage.builder().build();

        service.markProcessed(message);

        assertNotNull(message.getProcessedAt());
    }
}

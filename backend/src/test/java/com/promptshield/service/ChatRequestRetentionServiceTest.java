package com.promptshield.service;

import com.promptshield.repository.ChatRequestEventRepository;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ChatRequestRetentionServiceTest {

    @Test
    void purgesEventsOlderThanConfiguredRetentionWindow() {
        ChatRequestEventRepository repository = mock(ChatRequestEventRepository.class);
        Instant now = Instant.parse("2026-12-23T12:00:00Z");
        Instant expectedCutoff = now.minus(90, ChronoUnit.DAYS);
        when(repository.deleteByCreatedAtBefore(expectedCutoff)).thenReturn(3L);
        ChatRequestRetentionService service = new ChatRequestRetentionService(repository, 90);

        assertEquals(3L, service.purgeExpiredEvents(now));
        verify(repository).deleteByCreatedAtBefore(expectedCutoff);
    }

    @Test
    void rejectsNonPositiveRetentionWindow() {
        assertThrows(IllegalArgumentException.class,
                () -> new ChatRequestRetentionService(mock(ChatRequestEventRepository.class), 0));
    }
}

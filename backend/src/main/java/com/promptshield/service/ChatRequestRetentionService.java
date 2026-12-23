package com.promptshield.service;

import com.promptshield.repository.ChatRequestEventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

/** Removes old privacy-safe request metadata according to the configured retention window. */
@Service
public class ChatRequestRetentionService {
    private static final Logger log = LoggerFactory.getLogger(ChatRequestRetentionService.class);

    private final ChatRequestEventRepository events;
    private final int retentionDays;

    public ChatRequestRetentionService(ChatRequestEventRepository events,
                                       @Value("${app.monitoring.retention-days:90}") int retentionDays) {
        if (retentionDays < 1) {
            throw new IllegalArgumentException("app.monitoring.retention-days must be at least 1");
        }
        this.events = events;
        this.retentionDays = retentionDays;
    }

    @Scheduled(cron = "${app.monitoring.retention-cron:0 15 3 * * *}", zone = "UTC")
    @Transactional
    public void purgeExpiredEvents() {
        purgeExpiredEvents(Instant.now());
    }

    long purgeExpiredEvents(Instant now) {
        Instant cutoff = now.minus(retentionDays, ChronoUnit.DAYS);
        long deleted = events.deleteByCreatedAtBefore(cutoff);
        if (deleted > 0) {
            log.info("Purged {} expired dashboard request events", deleted);
        }
        return deleted;
    }
}

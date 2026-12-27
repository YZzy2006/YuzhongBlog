package com.ticketingsystem.yuzhonblog.service;

import com.ticketingsystem.yuzhonblog.config.AccessLogProperties;
import com.ticketingsystem.yuzhonblog.repository.AccessLogRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import java.time.Clock;
import java.time.Duration;

@Service
public class AccessLogMaintenance {
    private final AccessLogProperties properties;
    private final AccessLogRepository repository;
    private final Clock clock;
    @Autowired public AccessLogMaintenance(AccessLogProperties properties, AccessLogRepository repository) { this(properties, repository, Clock.systemUTC()); }
    AccessLogMaintenance(AccessLogProperties properties, AccessLogRepository repository, Clock clock) { this.properties = properties; this.repository = repository; this.clock = clock; }
    public int prune() {
        int removed = 0, budget = 50000;
        var cutoff = clock.instant().minus(Duration.ofDays(properties.getRetentionDays()));
        while (budget > 0) {
            var ids = repository.expiredIds(cutoff, PageRequest.of(0, Math.min(1000, budget)));
            if (ids.isEmpty()) break;
            repository.deleteAllByIdInBatch(ids); removed += ids.size(); budget -= ids.size();
        }
        long excess = repository.count() - properties.getMaxRecords();
        while (excess > 0 && budget > 0) {
            var ids = repository.oldestIds(PageRequest.of(0, (int) Math.min(Math.min(1000, budget), excess)));
            if (ids.isEmpty()) break;
            repository.deleteAllByIdInBatch(ids); removed += ids.size(); budget -= ids.size(); excess -= ids.size();
        }
        return removed;
    }
}

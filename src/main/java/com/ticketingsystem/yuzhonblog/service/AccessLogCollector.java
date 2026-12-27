package com.ticketingsystem.yuzhonblog.service;

import com.ticketingsystem.yuzhonblog.config.AccessLogProperties;
import com.ticketingsystem.yuzhonblog.dto.access.AccessLogSnapshot;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import java.time.Instant;
import java.util.ArrayList;
import java.util.concurrent.*;
import java.util.concurrent.atomic.LongAdder;

@Service
@Slf4j
public class AccessLogCollector implements AutoCloseable {
    public record CollectorStatus(boolean enabled, int queued, int capacity, long accepted, long written,
        long dropped, boolean writeHealthy, boolean maintenanceHealthy, Instant lastWrite, int retentionDays, int maxRecords) {}
    private final AccessLogProperties properties;
    private final AccessLogBatchWriter writer;
    private final AccessLogMaintenance maintenance;
    private final ArrayBlockingQueue<AccessLogSnapshot> queue;
    private final LongAdder accepted = new LongAdder(), written = new LongAdder(), dropped = new LongAdder();
    private volatile boolean closing, writeHealthy = true, maintenanceHealthy = true;
    private volatile Instant lastWrite;
    private long lastMaintenance, lastWarning;
    private ScheduledExecutorService executor;
    public AccessLogCollector(AccessLogProperties properties, AccessLogBatchWriter writer, AccessLogMaintenance maintenance) {
        this.properties = properties; this.writer = writer; this.maintenance = maintenance;
        queue = new ArrayBlockingQueue<>(properties.getQueueCapacity());
    }
    @PostConstruct public void start() {
        properties.zoneId();
        if (!properties.isEnabled()) return;
        executor = Executors.newSingleThreadScheduledExecutor(task -> { Thread thread = new Thread(task, "yuzhonblog-access-writer"); thread.setDaemon(true); return thread; });
        executor.scheduleWithFixedDelay(this::tick, 1, 1, TimeUnit.SECONDS);
    }
    public boolean offer(AccessLogSnapshot snapshot) {
        if (!properties.isEnabled() || closing || snapshot == null) return false;
        if (!queue.offer(snapshot)) { dropped.increment(); return false; }
        accepted.increment(); return true;
    }
    public synchronized void flushOnce() {
        var batch = new ArrayList<AccessLogSnapshot>(properties.getBatchSize());
        queue.drainTo(batch, properties.getBatchSize());
        if (batch.isEmpty()) return;
        try {
            writer.write(batch); written.add(batch.size()); writeHealthy = true; lastWrite = Instant.now();
        } catch (Exception error) {
            dropped.add(batch.size()); writeHealthy = false;
            long now = System.nanoTime();
            if (lastWarning == 0 || now - lastWarning > TimeUnit.MINUTES.toNanos(1)) {
                log.warn("Access-record batch could not be stored; discarded {} records", batch.size()); lastWarning = now;
            }
        }
    }
    private void tick() {
        try {
            flushOnce(); long now = System.nanoTime();
            if (lastMaintenance == 0 || now - lastMaintenance >= TimeUnit.MINUTES.toNanos(1)) {
                lastMaintenance = now;
                try { maintenance.prune(); maintenanceHealthy = true; }
                catch (Exception error) { maintenanceHealthy = false; log.warn("Access-record retention cleanup failed"); }
            }
        } catch (Exception error) { writeHealthy = false; log.warn("Access-record worker interrupted a processing cycle"); }
    }
    public void discard() { dropped.increment(); }
    public CollectorStatus status() {
        return new CollectorStatus(properties.isEnabled(), queue.size(), properties.getQueueCapacity(), accepted.sum(), written.sum(), dropped.sum(),
            writeHealthy, maintenanceHealthy, lastWrite, properties.getRetentionDays(), properties.getMaxRecords());
    }
    @Override @PreDestroy public void close() {
        if (closing) return;
        closing = true;
        if (executor != null) {
            executor.execute(this::flushOnce); executor.shutdown();
            try { if (!executor.awaitTermination(2, TimeUnit.SECONDS)) executor.shutdownNow(); }
            catch (InterruptedException error) { executor.shutdownNow(); Thread.currentThread().interrupt(); }
        }
        int remaining = queue.size(); queue.clear(); dropped.add(remaining);
    }
}

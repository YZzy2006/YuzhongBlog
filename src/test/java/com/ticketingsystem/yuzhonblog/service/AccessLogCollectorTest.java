package com.ticketingsystem.yuzhonblog.service;
import com.ticketingsystem.yuzhonblog.config.AccessLogProperties;
import com.ticketingsystem.yuzhonblog.dto.access.AccessLogSnapshot;
import org.junit.jupiter.api.Test;
import java.time.Instant;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
class AccessLogCollectorTest {
    private AccessLogSnapshot event() { return new AccessLogSnapshot(Instant.parse("2026-10-29T00:00:00Z"),"local","8.8.8.8","127.0.0.1","X-Real-IP","GET","/api/test?token=private",200,3,"https://user:pass@example.test/path?secret=1","agent",""); }
    @Test void boundedQueueDoesNotWaitAndReportsDiscardedRecords() {
        var props = new AccessLogProperties(); props.setQueueCapacity(1);
        var collector = new AccessLogCollector(props,mock(AccessLogBatchWriter.class),mock(AccessLogMaintenance.class));
        assertThat(collector.offer(event())).isTrue(); assertThat(collector.offer(event())).isFalse();
        assertThat(collector.status().queued()).isEqualTo(1); assertThat(collector.status().dropped()).isEqualTo(1);
    }
    @Test void databaseFailureIsContainedAndTheBatchIsNotRetriedForever() {
        var writer = mock(AccessLogBatchWriter.class); doThrow(new IllegalStateException("database")).when(writer).write(anyList());
        var collector = new AccessLogCollector(new AccessLogProperties(),writer,mock(AccessLogMaintenance.class)); collector.offer(event());
        assertThatCode(collector::flushOnce).doesNotThrowAnyException(); assertThat(collector.status().queued()).isZero(); assertThat(collector.status().dropped()).isEqualTo(1); assertThat(collector.status().writeHealthy()).isFalse();
    }
    @Test void flushHonorsBatchSizeAndCanRecover() {
        var props = new AccessLogProperties(); props.setBatchSize(1); var writer = mock(AccessLogBatchWriter.class);
        var collector = new AccessLogCollector(props,writer,mock(AccessLogMaintenance.class)); collector.offer(event());collector.offer(event()); collector.flushOnce();
        assertThat(collector.status().written()).isEqualTo(1);assertThat(collector.status().queued()).isEqualTo(1);verify(writer).write(argThat(list->list.size()==1));
    }
    @Test void disabledCollectionDoesNotWriteOrCountExpectedDiscards() {
        var props = new AccessLogProperties(); props.setEnabled(false); var collector = new AccessLogCollector(props,mock(AccessLogBatchWriter.class),mock(AccessLogMaintenance.class));
        assertThat(collector.offer(event())).isFalse();assertThat(collector.status().dropped()).isZero();
    }
    @Test void snapshotDropsQueryAndReferrerSecretsAndBoundsHeaders() {
        var item = event(); assertThat(item.requestPath()).isEqualTo("/api/test");assertThat(item.referrerOrigin()).isEqualTo("https://example.test");
        assertThat(AccessMetadata.clean("x\r\n"+"a".repeat(1000),512)).hasSize(512).doesNotContain("\r","\n");
    }
    @Test void workerShutdownIsBoundedAndIdempotent() {
        var writer=mock(AccessLogBatchWriter.class);var collector=new AccessLogCollector(new AccessLogProperties(),writer,mock(AccessLogMaintenance.class));
        collector.start();collector.offer(event());
        assertThatCode(collector::close).doesNotThrowAnyException();assertThatCode(collector::close).doesNotThrowAnyException();
        assertThat(collector.status().written()+collector.status().dropped()).isEqualTo(1);assertThat(collector.offer(event())).isFalse();
    }
}

package com.ticketingsystem.yuzhonblog.repository;

import com.ticketingsystem.yuzhonblog.entity.AccessLog;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Transactional(readOnly = true)
public interface AccessLogRepository extends JpaRepository<AccessLog, Long>, JpaSpecificationExecutor<AccessLog> {
    interface Counts { Long getRequests(); Long getIps(); Long getErrors(); Long getBlocked(); }
    interface IpCount { String getIp(); Long getHits(); Long getErrors(); Instant getLastSeen(); }
    interface DayCount { LocalDate getDay(); Long getHits(); }
    @Query("select count(a) as requests, count(distinct case when a.ipAddress <> 'unknown' then a.ipAddress else null end) as ips, sum(case when a.statusCode >= 400 then 1 else 0 end) as errors, sum(case when a.statusCode = 403 or a.statusCode = 429 then 1 else 0 end) as blocked from AccessLog a where a.occurredAt >= :start and a.occurredAt < :end")
    Counts summarize(@Param("start") Instant start, @Param("end") Instant end);
    @Query("select a.ipAddress as ip, count(a) as hits, sum(case when a.statusCode >= 400 then 1 else 0 end) as errors, max(a.occurredAt) as lastSeen from AccessLog a where a.occurredAt >= :start and a.occurredAt < :end and a.ipAddress <> 'unknown' group by a.ipAddress order by count(a) desc")
    List<IpCount> topIps(@Param("start") Instant start, @Param("end") Instant end, Pageable page);
    @Query("select a.ipAddress as ip, count(a) as hits, sum(case when a.statusCode >= 400 then 1 else 0 end) as errors, max(a.occurredAt) as lastSeen from AccessLog a where a.occurredAt >= :start and a.occurredAt < :end and a.ipAddress <> 'unknown' group by a.ipAddress")
    List<IpCount> recentIps(@Param("start") Instant start, @Param("end") Instant end);
    @Query("select a.visitDate as day, count(a) as hits from AccessLog a where a.occurredAt >= :start and a.occurredAt < :end group by a.visitDate order by a.visitDate")
    List<DayCount> dailyCounts(@Param("start") Instant start, @Param("end") Instant end);
    @Query("select a.id from AccessLog a where a.occurredAt < :cutoff order by a.occurredAt, a.id")
    List<Long> expiredIds(@Param("cutoff") Instant cutoff, Pageable page);
    @Query("select a.id from AccessLog a order by a.occurredAt, a.id")
    List<Long> oldestIds(Pageable page);
}

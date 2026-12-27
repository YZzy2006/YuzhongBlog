package com.ticketingsystem.yuzhonblog.service;

import com.ticketingsystem.yuzhonblog.common.BusinessException;
import com.ticketingsystem.yuzhonblog.common.ErrorCode;
import com.ticketingsystem.yuzhonblog.config.AccessLogProperties;
import com.ticketingsystem.yuzhonblog.dto.PageResult;
import com.ticketingsystem.yuzhonblog.dto.access.*;
import com.ticketingsystem.yuzhonblog.entity.AccessLog;
import com.ticketingsystem.yuzhonblog.repository.AccessLogRepository;
import com.ticketingsystem.yuzhonblog.security.IpExtractor;
import jakarta.persistence.criteria.Predicate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.*;
import java.util.*;

@Service
@Transactional(readOnly = true)
public class AccessLogQueryService {
    public record Window(Instant from, Instant to) {}
    private final AccessLogRepository repository;
    private final AccessLogProperties properties;
    private final AccessLogCollector collector;
    private final AccessGeoResolver regions;
    private final Clock clock;
    @Autowired public AccessLogQueryService(AccessLogRepository repository, AccessLogProperties properties, AccessLogCollector collector, AccessGeoResolver regions) {
        this(repository, properties, collector, regions, Clock.systemUTC());
    }
    AccessLogQueryService(AccessLogRepository repository, AccessLogProperties properties, AccessLogCollector collector, AccessGeoResolver regions, Clock clock) {
        this.repository = repository; this.properties = properties; this.collector = collector; this.regions = regions; this.clock = clock;
    }
    public Window window(String from, String to) {
        try {
            Instant end = parseTime(to, true, clock.instant());
            Instant start = parseTime(from, false, end.minus(Duration.ofHours(24)));
            if (!end.isAfter(start) || Duration.between(start, end).compareTo(Duration.ofDays(90)) > 0
                    || start.isBefore(Instant.parse("2000-01-01T00:00:00Z")) || end.isAfter(clock.instant().plus(Duration.ofDays(2)))) throw bad();
            return new Window(start, end);
        } catch (DateTimeException error) { throw bad(); }
    }
    private Instant parseTime(String value, boolean end, Instant fallback) {
        if (value == null || value.isBlank()) return fallback;
        if (value.length() > 40) throw bad();
        if (value.matches("\\d{4}-\\d{2}-\\d{2}")) {
            LocalDate day = LocalDate.parse(value);
            return (end ? day.plusDays(1) : day).atStartOfDay(properties.zoneId()).toInstant();
        }
        return Instant.parse(value);
    }
    public PageResult<AccessLogResponse> logs(String from, String to, String ip, String path, String status, int page, int size) {
        Window range = window(from, to);
        if (page < 0 || page > 100000 || size < 1 || size > 100 || (ip != null && ip.length() > 64) || (path != null && path.length() > 256)) throw bad();
        String address = ip == null || ip.isBlank() ? null : IpExtractor.normalizeLiteral(ip);
        if (ip != null && !ip.isBlank() && address == null) throw bad();
        String term = path == null ? "" : AccessMetadata.path(path);
        int[] codes = statusRange(status);
        Specification<AccessLog> filter = (root, query, builder) -> {
            List<Predicate> items = new ArrayList<>();
            items.add(builder.greaterThanOrEqualTo(root.get("occurredAt"), range.from())); items.add(builder.lessThan(root.get("occurredAt"), range.to()));
            if (address != null) items.add(builder.equal(root.get("ipAddress"), address));
            if (!term.isEmpty()) items.add(builder.like(root.get("requestPath"), "%" + term.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%", '\\'));
            if (codes != null) items.add(builder.between(root.get("statusCode"), codes[0], codes[1]));
            return builder.and(items.toArray(Predicate[]::new));
        };
        var result = repository.findAll(filter, PageRequest.of(page, size, Sort.by(Sort.Order.desc("occurredAt"), Sort.Order.desc("id"))));
        return PageResult.of(result.map(AccessLogResponse::from));
    }
    private int[] statusRange(String status) {
        if (status == null || status.isBlank()) return null;
        if (status.equals("errors")) return new int[] {400, 599};
        if (status.matches("[1-5]xx")) { int start = (status.charAt(0) - '0') * 100; return new int[] {start, start + 99}; }
        if (status.matches("[1-5][0-9]{2}")) { int code = Integer.parseInt(status); return new int[] {code, code}; }
        throw bad();
    }
    public AccessLogSummary summary(String from, String to) {
        Window range = window(from, to);
        var totals = repository.summarize(range.from(), range.to());
        Map<String, Long> recent = new HashMap<>();
        Instant recentFrom = clock.instant().minusSeconds(60), recentTo = clock.instant();
        if (recentFrom.isBefore(range.from())) recentFrom = range.from();
        if (recentTo.isAfter(range.to())) recentTo = range.to();
        if (recentTo.isAfter(recentFrom)) for (var row : repository.recentIps(recentFrom, recentTo)) recent.put(row.getIp(), n(row.getHits()));
        var top = repository.topIps(range.from(), range.to(), PageRequest.of(0, 10)).stream()
            .map(row -> new AccessLogSummary.IpRank(row.getIp(), n(row.getHits()), n(row.getErrors()), recent.getOrDefault(row.getIp(), 0L), row.getLastSeen())).toList();
        Map<LocalDate, Long> days = new HashMap<>();
        for (var row : repository.dailyCounts(range.from(), range.to())) days.put(row.getDay(), n(row.getHits()));
        List<AccessLogSummary.TrendPoint> trend = new ArrayList<>();
        LocalDate last = range.to().minusNanos(1).atZone(properties.zoneId()).toLocalDate();
        for (LocalDate date = range.from().atZone(properties.zoneId()).toLocalDate(); !date.isAfter(last); date = date.plusDays(1)) trend.add(new AccessLogSummary.TrendPoint(date, days.getOrDefault(date, 0L)));
        return new AccessLogSummary(range.from(), range.to(), properties.getZone(), n(totals.getRequests()), n(totals.getIps()), n(totals.getErrors()), n(totals.getBlocked()), top, trend, collector.status(), regions.status());
    }
    private static long n(Long value) { return value == null ? 0 : value; }
    private static BusinessException bad() { return new BusinessException(ErrorCode.BAD_REQUEST); }
}

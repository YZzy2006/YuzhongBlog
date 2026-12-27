package com.ticketingsystem.yuzhonblog.dto.access;
import com.ticketingsystem.yuzhonblog.service.AccessLogCollector.CollectorStatus;
import com.ticketingsystem.yuzhonblog.service.AccessGeoResolver.GeoStatus;
import java.time.*;
import java.util.List;
public record AccessLogSummary(Instant from, Instant to, String zone, long requests, long uniqueIps, long errors, long blocked,
    List<IpRank> topIps, List<TrendPoint> trend, CollectorStatus collector, GeoStatus geo) {
    public record IpRank(String ip, long requests, long errors, long recentRequests, Instant lastSeen) {}
    public record TrendPoint(LocalDate day, long requests) {}
}

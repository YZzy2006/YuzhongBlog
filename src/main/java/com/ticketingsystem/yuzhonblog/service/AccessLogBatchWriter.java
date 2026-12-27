package com.ticketingsystem.yuzhonblog.service;

import com.ticketingsystem.yuzhonblog.config.AccessLogProperties;
import com.ticketingsystem.yuzhonblog.dto.access.AccessLogSnapshot;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import java.util.*;

@Service
@RequiredArgsConstructor
public class AccessLogBatchWriter {
    private final JdbcTemplate jdbc;
    private final AccessLogProperties properties;
    private final AccessDeviceResolver devices;
    private final AccessGeoResolver regions;
    private static final String INSERT = "insert into access_log (occurred_at,visit_date,site_host,ip_address,peer_ip,ip_source,request_method,request_path,status_code,duration_ms,referrer_origin,user_agent,device_type,device_model,os_name,browser_name,location,location_kind) values ";
    @org.springframework.transaction.annotation.Transactional
    public void write(List<AccessLogSnapshot> batch) {
        if (batch.isEmpty()) return;
        List<Object[]> values = new ArrayList<>(batch.size());
        for (var item : batch) {
            var device = devices.resolve(item.userAgent(), item.modelHint());
            var region = regions.resolve(item.ipAddress());
            values.add(new Object[] { item.occurredAt().toEpochMilli(), item.occurredAt().atZone(properties.zoneId()).toLocalDate(),
                item.siteHost(), item.ipAddress(), item.peerIp(), item.ipSource(), item.requestMethod(), item.requestPath(), item.statusCode(), item.durationMs(),
                item.referrerOrigin(), item.userAgent(), device.type(), device.model(), device.os(), device.browser(), region.location(), region.kind() });
        }
        String sql = INSERT + String.join(",", Collections.nCopies(values.size(), "(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)"));
        jdbc.update(sql, statement -> {
            int parameter = 1;
            for (Object[] row : values) {
                statement.setLong(parameter++, (Long) row[0]);
                for (int i = 1; i < row.length; i++) statement.setObject(parameter++, row[i]);
            }
        });
    }
}

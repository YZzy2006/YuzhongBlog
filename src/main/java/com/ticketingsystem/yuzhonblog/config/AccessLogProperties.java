package com.ticketingsystem.yuzhonblog.config;

import jakarta.validation.constraints.*;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;
import java.time.ZoneId;

@Data
@Component
@Validated
@ConfigurationProperties(prefix = "app.access-log")
public class AccessLogProperties {
    private boolean enabled = true;
    @Min(1) @Max(100000) private int queueCapacity = 5000;
    @Min(1) @Max(1000) private int batchSize = 200;
    @Min(1) @Max(365) private int retentionDays = 30;
    @Min(1) @Max(5000000) private int maxRecords = 200000;
    private String zone = "Asia/Shanghai";
    private String geoipV4 = "";
    private String geoipV6 = "";
    public ZoneId zoneId() { return ZoneId.of(zone); }
}

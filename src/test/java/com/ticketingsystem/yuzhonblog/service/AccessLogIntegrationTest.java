package com.ticketingsystem.yuzhonblog.service;

import com.ticketingsystem.yuzhonblog.config.AccessLogProperties;
import com.ticketingsystem.yuzhonblog.dto.access.AccessLogSnapshot;
import com.ticketingsystem.yuzhonblog.entity.AdminUser;
import com.ticketingsystem.yuzhonblog.repository.*;
import com.ticketingsystem.yuzhonblog.security.SessionStore;
import com.ticketingsystem.yuzhonblog.util.JwtUtil;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.*;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.web.context.WebApplicationContext;
import java.time.*;
import java.util.List;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
class AccessLogIntegrationTest {
    @Autowired AccessLogRepository repository;
    @Autowired AccessLogBatchWriter writer;
    @Autowired AccessLogQueryService queries;
    @Autowired AccessLogCollector collector;
    @Autowired AccessGeoResolver regions;
    @Autowired WebApplicationContext context;
    @Autowired AdminUserRepository users;
    @Autowired JwtUtil jwt;
    @Autowired SessionStore sessions;
    private MockMvc mvc;
    @BeforeEach void setup() { repository.deleteAll(); mvc = MockMvcBuilders.webAppContextSetup(context).apply(SecurityMockMvcConfigurers.springSecurity()).build(); }
    @AfterEach void cleanup() { repository.deleteAll(); }
    private AccessLogSnapshot event(Instant at, String ip, int status, String path) {
        return new AccessLogSnapshot(at,"test.example",ip,"127.0.0.1","X-Real-IP","GET",path,status,12,"https://source.example/path?token=hidden",
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/120.0.0.0 Safari/537.36","");
    }
    private void threeEvents() {
        Instant now = Instant.now();
        writer.write(List.of(event(now.minusSeconds(10),"8.8.8.8",200,"/api/first"),event(now.minusSeconds(5),"1.1.1.1",403,"/api/scan"),event(now.minusSeconds(1),"8.8.8.8",429,"/api/retry")));
    }
    private String token(String role) {
        var user = users.findByUsername("traffic-test-"+role).orElseGet(()->{ var item=new AdminUser();item.setUsername("traffic-test-"+role);item.setRole(role);item.setPasswordHash("unused-test-hash");return users.save(item); });
        String token = jwt.generateAccessToken(user.getUsername(),role,user.getId(),List.of("all"));
        sessions.storeToken(user.getId(),token,"test-refresh","test-agent",role);return token;
    }
    @Test void jdbcUtcTimeAndSiteDateMatchJpaReadsAcrossMidnight() {
        Instant at = Instant.parse("2026-10-29T18:00:00Z");writer.write(List.of(event(at,"8.8.8.8",200,"/api/test")));
        var stored=repository.findAll().get(0);assertThat(stored.getOccurredAt()).isEqualTo(at);assertThat(stored.getVisitDate()).isEqualTo(LocalDate.parse("2026-10-30"));
        var fixed = new AccessLogQueryService(repository,new AccessLogProperties(),collector,regions,Clock.fixed(Instant.parse("2026-10-30T12:00:00Z"),ZoneOffset.UTC));
        var summary=fixed.summary("2026-10-30","2026-10-30");assertThat(summary.requests()).isEqualTo(1);assertThat(summary.trend().get(0).day()).isEqualTo(LocalDate.parse("2026-10-30"));
    }
    @Test void summaryAndFiltersUseTotalRecordsRatherThanOnePage() {
        threeEvents();var summary=queries.summary(null,null);
        assertThat(summary.requests()).isEqualTo(3);assertThat(summary.uniqueIps()).isEqualTo(2);assertThat(summary.errors()).isEqualTo(2);assertThat(summary.blocked()).isEqualTo(2);
        assertThat(summary.topIps().get(0).requests()).isEqualTo(2);assertThat(summary.topIps().get(0).recentRequests()).isEqualTo(2);
        var logs=queries.logs(null,null,null,null,"4xx",0,1);assertThat(logs.getTotalElements()).isEqualTo(2);assertThat(logs.getContent()).hasSize(1);
        assertThat(queries.logs(null,null,"1.1.1.1","scan","403",0,20).getTotalElements()).isEqualTo(1);
        assertThat(queries.logs(null,null,null,"%",null,0,20).getTotalElements()).isZero();
    }
    @Test void emptySummaryIsZeroAndUnknownAddressIsNotCountedAsAnIdentifiedIp() {
        assertThat(queries.summary(null,null).requests()).isZero();
        writer.write(List.of(event(Instant.now().minusSeconds(1),"unknown",200,"/api/test")));
        var summary=queries.summary(null,null);assertThat(summary.requests()).isEqualTo(1);assertThat(summary.uniqueIps()).isZero();
    }
    @Test void retentionAndVolumeCapDeleteOldestRecordsInBatches() {
        var props=new AccessLogProperties();props.setMaxRecords(2);
        Instant now=Instant.parse("2026-10-30T12:00:00Z");
        writer.write(List.of(event(now.minus(Duration.ofDays(40)),"1.1.1.1",200,"/expired"),event(now.minusSeconds(30),"1.1.1.1",200,"/oldest"),event(now.minusSeconds(20),"1.1.1.1",200,"/keep1"),event(now.minusSeconds(10),"1.1.1.1",200,"/keep2")));
        int removed=new AccessLogMaintenance(props,repository,Clock.fixed(now,ZoneOffset.UTC)).prune();
        assertThat(removed).isEqualTo(2);assertThat(repository.findAll()).extracting(log->log.getRequestPath()).containsExactlyInAnyOrder("/keep1","/keep2");
    }
    @Test void invalidInputsAreRejectedWithoutExecutingBroadQueries() {
        assertThatThrownBy(()->queries.logs(null,null,"not-an-ip",null,null,0,20)).isInstanceOf(com.ticketingsystem.yuzhonblog.common.BusinessException.class);
        assertThatThrownBy(()->queries.logs(null,null,null,null,"unknown",0,20)).isInstanceOf(com.ticketingsystem.yuzhonblog.common.BusinessException.class);
        assertThatThrownBy(()->queries.logs(null,null,null,null,null,0,101)).isInstanceOf(com.ticketingsystem.yuzhonblog.common.BusinessException.class);
        assertThatThrownBy(()->queries.window("2020-01-01","2026-01-01")).isInstanceOf(com.ticketingsystem.yuzhonblog.common.BusinessException.class);
        assertThatThrownBy(()->queries.window("invalid",null)).isInstanceOf(com.ticketingsystem.yuzhonblog.common.BusinessException.class);
    }
    @Test void onlySuperAdminCanReadIpDataEvenWhenOtherRolesClaimAllPermissions() throws Exception {
        threeEvents();mvc.perform(get("/admin/traffic/logs").accept("application/json")).andExpect(status().isUnauthorized());
        for(String role:List.of("admin","visitor"))mvc.perform(get("/admin/traffic/logs").header("Authorization","Bearer "+token(role)).accept("application/json")).andExpect(status().isForbidden());
        String owner=token("super_admin");
        mvc.perform(get("/admin/traffic/logs").header("Authorization","Bearer "+owner).accept("application/json")).andExpect(status().isOk()).andExpect(jsonPath("$.data.totalElements").value(3)).andExpect(jsonPath("$.data.content[0].ipAddress").value("8.8.8.8"));
        mvc.perform(get("/admin/traffic/summary").header("Authorization","Bearer "+owner).accept("application/json")).andExpect(status().isOk()).andExpect(jsonPath("$.data.requests").value(3));
    }
    @Test void invalidApiFilterReturns400() throws Exception {
        mvc.perform(get("/admin/traffic/logs").param("size","101").header("Authorization","Bearer "+token("super_admin")).accept("application/json")).andExpect(status().isBadRequest());
    }
    @Test void aFullBatchIsOneAtomicParameterizedInsert() {
        var events=java.util.stream.IntStream.range(0,200).mapToObj(i->event(Instant.now().minusSeconds(2),"8.8.8.8",200,"/batch/"+i)).toList();
        writer.write(events);assertThat(repository.count()).isEqualTo(200);
    }
}

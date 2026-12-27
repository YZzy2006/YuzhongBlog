package com.ticketingsystem.yuzhonblog.entity;

import com.ticketingsystem.yuzhonblog.common.BaseEntity;
import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@Entity
@Table(name = "subscriber", indexes = {
    @Index(name = "idx_subscriber_status", columnList = "status"),
    @Index(name = "idx_subscriber_token", columnList = "unsubscribe_token"),
    @Index(name = "idx_subscriber_confirm_token", columnList = "confirm_token")
})
public class Subscriber extends BaseEntity {

    @Column(nullable = false, unique = true, length = 200)
    private String email;

    /** pending(待确认) / active(已确认) / unsubscribed(已退订) */
    @Column(length = 20)
    private String status = "active";

    /** 退订链接令牌 */
    @Column(name = "unsubscribe_token", nullable = false, length = 64)
    private String unsubscribeToken;

    /** 订阅确认链接令牌（确认后置空，一次性） */
    @Column(name = "confirm_token", length = 64)
    private String confirmToken;

    /** 订阅确认码（6 位数字，仅存于邮件正文，激活需同时校验 token + 确认码，防邮件客户端自动扫描激活） */
    @Column(name = "confirm_code", length = 8)
    private String confirmCode;

    /** 订阅确认链接过期时间（默认 24h） */
    @Column(name = "confirm_token_expiry")
    private java.time.LocalDateTime confirmTokenExpiry;

    @Column(name = "unsubscribed_at")
    private java.time.LocalDateTime unsubscribedAt;
}

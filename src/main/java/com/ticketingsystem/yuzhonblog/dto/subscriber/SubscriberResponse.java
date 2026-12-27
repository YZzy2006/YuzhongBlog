package com.ticketingsystem.yuzhonblog.dto.subscriber;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.ticketingsystem.yuzhonblog.entity.Subscriber;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class SubscriberResponse {

    private Long id;
    private String email;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime unsubscribedAt;

    public static SubscriberResponse from(Subscriber sub) {
        SubscriberResponse resp = new SubscriberResponse();
        resp.setId(sub.getId());
        resp.setEmail(sub.getEmail());
        resp.setStatus(sub.getStatus());
        resp.setCreatedAt(sub.getCreatedAt());
        resp.setUnsubscribedAt(sub.getUnsubscribedAt());
        return resp;
    }
}

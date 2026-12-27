package com.ticketingsystem.yuzhonblog.dto.subscriber;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SubscriptionResult {

    /** true = 已发确认邮件待用户确认；false = 已直接激活 */
    private boolean pendingApproval;
}

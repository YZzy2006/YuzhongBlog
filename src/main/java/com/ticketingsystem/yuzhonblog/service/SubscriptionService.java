package com.ticketingsystem.yuzhonblog.service;

import com.ticketingsystem.yuzhonblog.common.BusinessException;
import com.ticketingsystem.yuzhonblog.common.ErrorCode;
import com.ticketingsystem.yuzhonblog.dto.subscriber.SubscriberResponse;
import com.ticketingsystem.yuzhonblog.dto.subscriber.SubscriptionResult;
import com.ticketingsystem.yuzhonblog.entity.Subscriber;
import com.ticketingsystem.yuzhonblog.repository.SubscriberRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

@Slf4j
@Service
@RequiredArgsConstructor
public class SubscriptionService {

    private static final String STATUS_ACTIVE = "active";
    private static final String STATUS_PENDING = "pending";
    private static final String STATUS_UNSUBSCRIBED = "unsubscribed";

    /** 订阅确认链接有效期（小时） */
    private static final long CONFIRM_EXPIRE_HOURS = 24;

    private final SubscriberRepository subscriberRepository;
    private final MailConfigService mailConfigService;
    private final MailSendService mailSendService;

    /**
     * 订阅（double opt-in）。邮件已配置时进入 pending 待确认状态并发送确认邮件；
     * 邮件未配置时降级直接激活（无轰炸风险，因为从不发信）。
     * 不加方法级事务：saveAndFlush 自身原子，唯一冲突在其内部抛出即可被 catch，
     * 避免外层事务因 Hibernate Session 污染而被标记 rollback-only。
     */
    public SubscriptionResult subscribe(String email) {
        if (!StringUtils.hasText(email) || !email.matches("^[\\w.%+-]+@[\\w.-]+\\.[A-Za-z]{2,}$")) {
            throw new BusinessException(ErrorCode.BAD_REQUEST.getCode(), "邮箱格式不正确");
        }
        email = email.trim().toLowerCase();
        try {
            Subscriber sub = subscriberRepository.findByEmail(email).orElse(null);

            // 邮件未配置：直接激活（维持旧行为，无轰炸风险）
            if (!isMailReady()) {
                log.info("[订阅诊断] {} 邮件未就绪→走降级直接激活", email);
                if (sub == null) {
                    sub = new Subscriber();
                    sub.setEmail(email);
                    sub.setUnsubscribeToken(UUID.randomUUID().toString().replace("-", ""));
                } else {
                    // 重新订阅时轮换退订 token，防止泄露的旧 token 永久有效
                    sub.setUnsubscribeToken(UUID.randomUUID().toString().replace("-", ""));
                }
                sub.setStatus(STATUS_ACTIVE);
                sub.setUnsubscribedAt(null);
                sub.setConfirmToken(null);
                sub.setConfirmCode(null);
                sub.setConfirmTokenExpiry(null);
                subscriberRepository.saveAndFlush(sub);
                return new SubscriptionResult(false);
            }

            // 邮件已配置：double opt-in
            if (sub != null && STATUS_ACTIVE.equals(sub.getStatus())) {
                // 已确认订阅，幂等
                log.info("[订阅诊断] {} 已确认订阅，幂等返回", email);
                return new SubscriptionResult(false);
            }
            // pending 且确认链接未过期：不重发（防反复提交轰炸确认邮件），提示请查收
            if (sub != null && STATUS_PENDING.equals(sub.getStatus())
                    && sub.getConfirmTokenExpiry() != null
                    && sub.getConfirmTokenExpiry().isAfter(LocalDateTime.now())) {
                log.info("[订阅诊断] {} pending未过期，不重发", email);
                return new SubscriptionResult(true);
            }
            boolean pending;
            if (sub == null) {
                sub = new Subscriber();
                sub.setEmail(email);
                sub.setUnsubscribeToken(UUID.randomUUID().toString().replace("-", ""));
                pending = true;
            } else {
                // 退订后重新订阅 / pending 已过期：重新走确认并重发确认邮件
                sub.setUnsubscribeToken(UUID.randomUUID().toString().replace("-", ""));
                pending = true;
            }
            sub.setStatus(STATUS_PENDING);
            sub.setUnsubscribedAt(null);
            sub.setConfirmToken(UUID.randomUUID().toString().replace("-", ""));
            sub.setConfirmCode(generateConfirmCode());
            sub.setConfirmTokenExpiry(LocalDateTime.now().plusHours(CONFIRM_EXPIRE_HOURS));
            // saveAndFlush：唯一冲突在方法内立即抛出，才能被下方 catch 捕获
            subscriberRepository.saveAndFlush(sub);
            // 异步发确认邮件（不阻塞订阅接口返回）
            log.info("[订阅诊断] {} 进入待确认，触发异步发确认邮件", email);
            mailSendService.sendConfirmationEmail(sub);
            return new SubscriptionResult(pending);
        } catch (DataIntegrityViolationException e) {
            // 两请求同时订阅同邮箱，后者插入唯一冲突 → 幂等视为已订阅
            log.debug("邮箱 {} 并发订阅冲突，视为已订阅", email);
            return new SubscriptionResult(false);
        }
    }

    /** 查询订阅状态（供确认页链接失效时自查）：active / pending / unsubscribed / none */
    public String getStatus(String email) {
        if (!StringUtils.hasText(email)) return "none";
        Subscriber sub = subscriberRepository.findByEmail(email.trim().toLowerCase()).orElse(null);
        if (sub == null) return "none";
        return sub.getStatus();
    }

    /** 校验确认 token 是否有效（存在且未过期且未使用），供确认页判断 */
    public boolean isValidConfirmToken(String token) {
        if (!StringUtils.hasText(token)) return false;
        Subscriber sub = subscriberRepository.findByConfirmToken(token.trim()).orElse(null);
        if (sub == null) return false;
        return sub.getConfirmTokenExpiry() == null || !sub.getConfirmTokenExpiry().isBefore(LocalDateTime.now());
    }

    /**
     * 确认订阅：需同时校验 token + 确认码。
     * 确认码仅存于邮件正文、不在 URL 中——邮件客户端/扫描器自动 GET 链接也拿不到确认码，
     * 从而无法自动激活，从根源杜绝 QQ 等邮件服务商的链接扫描。
     */
    public void confirmByTokenAndCode(String token, String code) {
        if (token != null) token = token.trim();
        if (code != null) code = code.trim();
        if (!StringUtils.hasText(token)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST.getCode(), "确认链接无效");
        }
        log.info("[订阅诊断] 确认接口(POST)被调用, token前缀={}", token.length() > 8 ? token.substring(0, 8) : token);
        Subscriber sub = subscriberRepository.findByConfirmToken(token).orElse(null);
        if (sub == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST.getCode(), "确认链接无效或已使用，请重新订阅");
        }
        if (sub.getConfirmTokenExpiry() != null && sub.getConfirmTokenExpiry().isBefore(LocalDateTime.now())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST.getCode(), "确认链接已过期，请重新订阅");
        }
        // 校验确认码：防止邮件客户端/扫描器自动访问链接激活
        if (!StringUtils.hasText(sub.getConfirmCode()) || !sub.getConfirmCode().equals(code)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST.getCode(), "确认码不正确，请核对邮件中的确认码");
        }
        log.info("[订阅诊断] 确认成功 -> {} 状态改为active", sub.getEmail());
        sub.setStatus(STATUS_ACTIVE);
        sub.setConfirmToken(null); // 一次性
        sub.setConfirmCode(null);
        sub.setConfirmTokenExpiry(null);
        sub.setUnsubscribedAt(null);
        subscriberRepository.save(sub);
    }

    /** 生成 6 位数字确认码 */
    private String generateConfirmCode() {
        return String.format("%06d", ThreadLocalRandom.current().nextInt(1000000));
    }

    /** 后台退订/恢复切换（active/pending → 退订；unsubscribed → 恢复已确认） */
    public void toggleSubscription(Long id) {
        Subscriber sub = subscriberRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.BAD_REQUEST.getCode(), "订阅记录不存在"));
        if (STATUS_UNSUBSCRIBED.equals(sub.getStatus())) {
            log.info("[订阅诊断] 后台恢复订阅 -> {} 状态改为active", sub.getEmail());
            sub.setStatus(STATUS_ACTIVE);
            sub.setUnsubscribedAt(null);
            sub.setConfirmToken(null);
            sub.setConfirmCode(null);
            sub.setConfirmTokenExpiry(null);
        } else {
            log.info("[订阅诊断] 后台退订 -> {} 状态改为unsubscribed", sub.getEmail());
            sub.setStatus(STATUS_UNSUBSCRIBED);
            sub.setUnsubscribedAt(LocalDateTime.now());
            sub.setConfirmToken(null);
            sub.setConfirmCode(null);
            sub.setConfirmTokenExpiry(null);
        }
        subscriberRepository.save(sub);
    }

    /** 后台彻底删除订阅记录 */
    public void deleteSubscription(Long id) {
        Subscriber sub = subscriberRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.BAD_REQUEST.getCode(), "订阅记录不存在"));
        subscriberRepository.delete(sub);
    }

    /** SMTP 是否配置完整（能发确认邮件） */
    private boolean isMailReady() {
        boolean enabled = mailConfigService.isEnabled();
        boolean hasUser = StringUtils.hasText(mailConfigService.getUsername());
        String pwd = mailConfigService.getDecryptedPassword();
        boolean hasPwd = StringUtils.hasText(pwd);
        log.info("[订阅诊断] isMailReady: enabled={}, 有发信邮箱={}, 授权码解密成功且非空={}",
                enabled, hasUser, hasPwd);
        return enabled && hasUser && hasPwd;
    }

    public void unsubscribeByToken(String token) {
        Subscriber sub = subscriberRepository.findByUnsubscribeToken(token).orElse(null);
        if (sub == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST.getCode(), "无效的退订链接");
        }
        sub.setStatus(STATUS_UNSUBSCRIBED);
        sub.setUnsubscribedAt(LocalDateTime.now());
        subscriberRepository.save(sub);
    }

    /** 活跃订阅者数量（前台展示） */
    public long countActive() {
        return subscriberRepository.countByStatus(STATUS_ACTIVE);
    }

    /** 后台分页 + 邮箱关键词搜索 + 状态筛选（status 为空 = 全部状态） */
    public Page<SubscriberResponse> pageSearch(String keyword, String status, int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));
        boolean hasKeyword = StringUtils.hasText(keyword);
        boolean hasStatus = StringUtils.hasText(status);
        Page<Subscriber> result;
        if (hasStatus && hasKeyword) {
            result = subscriberRepository.findByStatusAndEmailContainingIgnoreCase(status, keyword.trim(), pageable);
        } else if (hasStatus) {
            result = subscriberRepository.findByStatus(status, pageable);
        } else if (hasKeyword) {
            result = subscriberRepository.findByEmailContainingIgnoreCase(keyword.trim(), pageable);
        } else {
            result = subscriberRepository.findAll(pageable);
        }
        return result.map(SubscriberResponse::from);
    }

    /** 导出用：全部活跃订阅者邮箱 */
    public List<String> listActiveEmails() {
        return subscriberRepository.findByStatus(STATUS_ACTIVE).stream()
                .map(Subscriber::getEmail)
                .toList();
    }
}

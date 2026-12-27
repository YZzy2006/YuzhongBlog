package com.ticketingsystem.yuzhonblog.controller;

import com.ticketingsystem.yuzhonblog.common.ApiResponse;
import com.ticketingsystem.yuzhonblog.dto.subscriber.SubscriptionResult;
import com.ticketingsystem.yuzhonblog.service.SubscriptionService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/subscription")
@RequiredArgsConstructor
public class SubscriptionController {

    private final SubscriptionService subscriptionService;

    @PostMapping
    public ApiResponse<SubscriptionResult> subscribe(@Valid @RequestBody SubscribeRequest request) {
        return ApiResponse.success(subscriptionService.subscribe(request.getEmail()));
    }

    @GetMapping("/count")
    public ApiResponse<Long> count() {
        return ApiResponse.success(subscriptionService.countActive());
    }

    @GetMapping("/confirm")
    public String confirmPage(@RequestParam(required = false) String token) {
        // GET 只返回确认页，不改变状态——防止邮件客户端/扫描器自动 GET 链接导致误激活
        if (!subscriptionService.isValidConfirmToken(token)) {
            return CONFIRM_ERROR_HTML.replace("__MSG__", "确认链接无效或已使用，请重新订阅");
        }
        return CONFIRM_PAGE_HTML.replace("__TOKEN__", token);
    }

    /** 用户点击"确认订阅"按钮后执行真正的激活（POST）——需 token + 确认码 */
    @PostMapping("/confirm")
    public String confirm(@RequestParam(required = false) String token,
                          @RequestParam(required = false) String code) {
        if (!StringUtils.hasText(token)) {
            return CONFIRM_ERROR_HTML.replace("__MSG__", "确认链接无效，请从邮件中的链接进入");
        }
        try {
            subscriptionService.confirmByTokenAndCode(token, code);
        } catch (com.ticketingsystem.yuzhonblog.common.BusinessException e) {
            return CONFIRM_ERROR_HTML.replace("__MSG__", e.getMessage());
        }
        return CONFIRM_SUCCESS_HTML;
    }

    /** 确认链接失效时自查订阅状态 */
    @GetMapping("/status")
    public ApiResponse<Map<String, String>> status(@RequestParam String email) {
        return ApiResponse.success(Map.of("status", subscriptionService.getStatus(email)));
    }

    private static final String CONFIRM_PAGE_HTML = """
            <html><body style='font-family:sans-serif;text-align:center;padding:60px;background:#f8fafc'>
            <div style='max-width:400px;margin:0 auto;background:#fff;border:1px solid #e2e8f0;border-radius:12px;padding:32px'>
            <h2 style='color:#111;margin:0 0 8px'>确认订阅</h2>
            <p style='color:#4b5563;margin:0 0 24px'>请在下框输入邮件中的 6 位确认码，然后点确认。</p>
            <form method='POST' action='/api/subscription/confirm'>
              <input type='hidden' name='token' value='__TOKEN__' />
              <input name='code' type='text' inputmode='numeric' maxlength='6' required
                     placeholder='输入 6 位确认码'
                     style='width:100%;box-sizing:border-box;padding:12px;text-align:center;font-size:20px;letter-spacing:6px;border:1px solid #cbd5e1;border-radius:8px;margin-bottom:12px' />
              <button type='submit' style='width:100%;padding:12px;background:#3b82f6;color:#fff;border:none;border-radius:8px;font-size:16px;font-weight:600;cursor:pointer'>确认订阅</button>
            </form>
            <p style='color:#9ca3af;font-size:12px;margin:16px 0 0'>如果你没有订阅过本博客，请忽略这封邮件。</p>
            </div>
            </body></html>
            """;

    private static final String CONFIRM_SUCCESS_HTML = """
            <html><body style='font-family:sans-serif;text-align:center;padding:60px'>
            <h2>订阅确认成功</h2>
            <p>你已成功订阅本博客，之后新文章发布会推送到你的邮箱。</p>
            <p>如需退订，可在邮件中点击退订链接。</p>
            </body></html>
            """;

    private static final String CONFIRM_ERROR_HTML = """
            <html><body style='font-family:sans-serif;text-align:center;padding:60px'>
            <h2>确认失败</h2>
            <p>__MSG__</p>
            <p>如果你的邮箱其实已经订阅成功，可以输入邮箱查看当前订阅状态：</p>
            <input id='email' type='email' placeholder='输入你的邮箱' style='padding:8px 12px;width:260px;border:1px solid #ccc;border-radius:6px;font-size:14px' />
            <button onclick='check()' style='padding:8px 16px;margin-left:8px;background:#3b82f6;color:#fff;border:none;border-radius:6px;font-size:14px;cursor:pointer'>查询状态</button>
            <p id='result' style='margin-top:16px;font-weight:600'></p>
            <script>
            function check() {
              var email = document.getElementById('email').value.trim();
              var el = document.getElementById('result');
              if (!email) { el.textContent = '请输入邮箱'; return; }
              fetch('/api/subscription/status?email=' + encodeURIComponent(email))
                .then(function(r) { return r.json(); })
                .then(function(d) {
                  var s = d.data && d.data.status;
                  if (s === 'active') el.textContent = '✅ 你已订阅成功，无需重复操作。';
                  else if (s === 'pending') el.textContent = '⏳ 你有一封待确认邮件，请查收最新邮件并点击其中的确认链接。';
                  else if (s === 'unsubscribed') el.textContent = '你已退订。如果想重新订阅，回到博客输入邮箱即可。';
                  else el.textContent = '未找到该邮箱的订阅记录，可回到博客重新订阅。';
                })
                .catch(function() { el.textContent = '查询失败，请稍后再试'; });
            }
            </script>
            </body></html>
            """;

    @GetMapping("/unsubscribe")
    public String unsubscribe(@RequestParam String token) {
        try {
            subscriptionService.unsubscribeByToken(token);
        } catch (com.ticketingsystem.yuzhonblog.common.BusinessException e) {
            return "<html><body style='font-family:sans-serif;text-align:center;padding:60px'>"
                    + "<h2>退订失败</h2><p>" + e.getMessage() + "</p></body></html>";
        }
        return "<html><body style='font-family:sans-serif;text-align:center;padding:60px'>"
                + "<h2>已退订成功</h2><p>你已不再接收本博客的新文章通知。</p></body></html>";
    }

    @Data
    public static class SubscribeRequest {
        @NotBlank
        @Email
        private String email;
    }
}

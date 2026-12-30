package com.tourism.user.controller;

import com.tourism.common.result.R;
import com.tourism.user.service.NotifyService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 内部接口：供其他服务（如 content 审核通过后）发站内信。
 * 走 /internal/** 前缀，网关不转发；由 InternalTokenFilter 校验 X-Internal-Token。
 */
@RestController
public class InternalNotifyController {

    private final NotifyService notifyService;

    public InternalNotifyController(NotifyService notifyService) {
        this.notifyService = notifyService;
    }

    @PostMapping("/internal/notify")
    public R<Void> notify(@RequestBody Map<String, Object> body) {
        Long userId = body.get("userId") == null ? null : Long.valueOf(String.valueOf(body.get("userId")));
        if (userId == null) return R.fail(400, "userId 不能为空");
        notifyService.send(userId,
                body.get("title") == null ? "系统通知" : String.valueOf(body.get("title")),
                body.get("content") == null ? "" : String.valueOf(body.get("content")),
                body.get("type") == null ? "SYSTEM" : String.valueOf(body.get("type")));
        return R.ok();
    }
}

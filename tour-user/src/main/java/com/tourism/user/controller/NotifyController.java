package com.tourism.user.controller;

import com.tourism.common.exception.BizException;
import com.tourism.common.result.R;
import com.tourism.common.security.UserContext;
import com.tourism.user.entity.UserNotify;
import com.tourism.user.service.NotifyService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** 站内信接口（用户端 /api/v1/user/notify/**），需登录。 */
@RestController
public class NotifyController {

    private final NotifyService notifyService;

    public NotifyController(NotifyService notifyService) {
        this.notifyService = notifyService;
    }

    private Long uid() {
        Long id = UserContext.userId();
        if (id == null) throw new BizException(401, "请先登录");
        return id;
    }

    @GetMapping("/api/v1/user/notify/list")
    public R<List<UserNotify>> list(@RequestParam(defaultValue = "false") boolean onlyUnread) {
        return R.ok(notifyService.list(uid(), onlyUnread));
    }

    @GetMapping("/api/v1/user/notify/unread")
    public R<Map<String, Object>> unread() {
        return R.ok(notifyService.unreadCount(uid()));
    }

    @PostMapping("/api/v1/user/notify/{id}/read")
    public R<Void> read(@PathVariable Long id) {
        notifyService.markRead(uid(), id);
        return R.ok();
    }

    @PostMapping("/api/v1/user/notify/read-all")
    public R<Void> readAll() {
        notifyService.markAllRead(uid());
        return R.ok();
    }
}

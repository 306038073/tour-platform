package com.tourism.user.controller;

import com.tourism.common.result.R;
import com.tourism.user.dto.AdminLoginResponse;
import com.tourism.user.dto.LoginRequest;
import com.tourism.user.service.AdminAuthService;
import com.tourism.user.service.MemberLevelService;
import com.tourism.user.service.PointService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 管理员接口（M1）：管理员登录 + 积分加扣。
 *
 * <p>路径都带 /admin/：网关对 /api/v1/&lt;服务&gt;/admin/** 要求 role=ADMIN，否则 403；
 * 其中 /admin/login 在白名单里（登录前还没有 token）。
 */
@RestController
@RequestMapping("/api/v1/user/admin")
public class AdminController {

    private final AdminAuthService adminAuthService;
    private final PointService pointService;
    private final MemberLevelService memberLevelService;

    public AdminController(AdminAuthService adminAuthService, PointService pointService,
                           MemberLevelService memberLevelService) {
        this.adminAuthService = adminAuthService;
        this.pointService = pointService;
        this.memberLevelService = memberLevelService;
    }

    /** 管理员登录（不需要 token，网关白名单） */
    @PostMapping("/login")
    public R<AdminLoginResponse> login(@Valid @RequestBody LoginRequest req) {
        return R.ok(adminAuthService.login(req));
    }

    /** 给指定用户加积分（管理员）：会按累计积分自动升会员等级 */
    @PostMapping("/point/add")
    public R<Map<String, Object>> addPoint(@Valid @RequestBody PointChangeRequest req) {
        int balance = pointService.addPoints(req.getUserId(), req.getValue(), req.getReason(),
                req.getBizNo(), req.getRemark());
        return R.ok(result(req.getUserId(), req.getValue(), balance, req.getReason()));
    }

    /** 给指定用户扣积分（管理员）：余额不足报 10009，不会扣成负数 */
    @PostMapping("/point/deduct")
    public R<Map<String, Object>> deductPoint(@Valid @RequestBody PointChangeRequest req) {
        int balance = pointService.deductPoints(req.getUserId(), req.getValue(), req.getReason(),
                req.getBizNo(), req.getRemark());
        return R.ok(result(req.getUserId(), -req.getValue(), balance, req.getReason()));
    }

    /** 查询某用户的会员等级/积分（管理员） */
    @GetMapping("/point/balance")
    public R<Map<String, Object>> userBalance(@RequestParam @NotNull Long userId) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("userId", userId);
        data.put("points", pointService.balance(userId));
        data.put("memberLevel", memberLevelService.refreshLevel(userId));
        return R.ok(data);
    }

    private Map<String, Object> result(Long userId, int change, int balance, String reason) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("userId", userId);
        data.put("change", change);
        data.put("balance", balance);
        data.put("reason", reason);
        data.put("memberLevel", memberLevelService.refreshLevel(userId));
        return data;
    }

    @Data
    public static class PointChangeRequest {
        @NotNull(message = "userId 不能为空")
        private Long userId;
        @NotNull(message = "value 不能为空")
        private Integer value;
        /** 变动原因：ADMIN_ADD / ADMIN_DEDUCT / 以后 ORDER_PAY / REVIEW 等 */
        private String reason = "ADMIN_ADJUST";
        /** 业务单号（幂等用，可不传） */
        private String bizNo;
        private String remark;
    }
}

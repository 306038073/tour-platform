package com.tourism.user.controller;

import com.tourism.common.result.R;
import com.tourism.common.security.UserContext;
import com.tourism.user.dto.PointLogVO;
import com.tourism.user.service.PointService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** 积分查询接口（路径：/api/v1/user/point...）。加/扣积分的后台入口放在管理员接口里（M5）。 */
@RestController
@RequestMapping("/api/v1/user/point")
public class PointController {

    private final PointService pointService;

    public PointController(PointService pointService) {
        this.pointService = pointService;
    }

    /** 我的积分余额 */
    @GetMapping("/balance")
    public R<Map<String, Object>> balance() {
        return R.ok(Map.of("points", pointService.balance(UserContext.userId())));
    }

    /** 我的积分流水 */
    @GetMapping("/logs")
    public R<List<PointLogVO>> logs(@RequestParam(defaultValue = "20") int limit) {
        return R.ok(pointService.logs(UserContext.userId(), limit));
    }
}

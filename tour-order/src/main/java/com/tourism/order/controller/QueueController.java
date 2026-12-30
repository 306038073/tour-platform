package com.tourism.order.controller;

import com.tourism.common.exception.BizException;
import com.tourism.common.result.R;
import com.tourism.common.security.UserContext;
import com.tourism.order.entity.QueueTicket;
import com.tourism.order.service.QueueService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** 用户端排队接口（/api/v1/order/queue/**，需登录）。 */
@RestController
@RequestMapping("/api/v1/order/queue")
public class QueueController {

    private final QueueService queueService;

    public QueueController(QueueService queueService) {
        this.queueService = queueService;
    }

    private Long uid() {
        Long id = UserContext.userId();
        if (id == null) throw new BizException(401, "请先登录");
        return id;
    }

    @PostMapping("/take")
    public R<Map<String, Object>> take(@RequestParam Long scenicId, @RequestParam(required = false) Long spotId) {
        return R.ok(queueService.take(uid(), scenicId, spotId));
    }

    @GetMapping("/my")
    public R<QueueTicket> my() {
        return R.ok(queueService.my(uid()));
    }

    @PostMapping("/{id}/pass")
    public R<QueueTicket> pass(@PathVariable Long id) {
        return R.ok(queueService.pass(id, uid()));
    }

    @PostMapping("/{id}/cancel")
    public R<QueueTicket> cancel(@PathVariable Long id) {
        return R.ok(queueService.cancel(id, uid()));
    }
}

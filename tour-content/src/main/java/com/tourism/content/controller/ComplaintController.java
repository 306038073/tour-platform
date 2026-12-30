package com.tourism.content.controller;

import com.tourism.common.exception.BizException;
import com.tourism.common.result.R;
import com.tourism.common.security.UserContext;
import com.tourism.content.dto.ComplaintSaveRequest;
import com.tourism.content.entity.Complaint;
import com.tourism.content.service.ComplaintService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 投诉客服接口（用户端 /api/v1/content/complaint）。 */
@RestController
@RequestMapping("/api/v1/content/complaint")
public class ComplaintController {

    private final ComplaintService complaintService;

    public ComplaintController(ComplaintService complaintService) {
        this.complaintService = complaintService;
    }

    private Long uid() {
        Long id = UserContext.userId();
        if (id == null) throw new BizException(401, "请先登录");
        return id;
    }

    @PostMapping
    public R<Complaint> submit(@Valid @RequestBody ComplaintSaveRequest req) {
        return R.ok(complaintService.submit(uid(), req));
    }

    @GetMapping("/my")
    public R<List<Complaint>> my() {
        return R.ok(complaintService.my(uid()));
    }
}

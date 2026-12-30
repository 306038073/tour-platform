package com.tourism.content.controller;

import com.tourism.common.exception.BizException;
import com.tourism.common.result.R;
import com.tourism.common.security.UserContext;
import com.tourism.content.dto.ReviewSaveRequest;
import com.tourism.content.entity.Review;
import com.tourism.content.service.ReviewService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** 评价晒单接口（/api/v1/content/review）。 */
@RestController
@RequestMapping("/api/v1/content/review")
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    private Long uid() {
        Long id = UserContext.userId();
        if (id == null) throw new BizException(401, "请先登录");
        return id;
    }

    /** 公开：某对象的评价列表 + 平均分 */
    @GetMapping
    public R<Map<String, Object>> list(@RequestParam(required = false, defaultValue = "SCENIC") String targetType,
                                       @RequestParam Long targetId,
                                       @RequestParam(defaultValue = "1") int page,
                                       @RequestParam(defaultValue = "10") int size) {
        return R.ok(reviewService.list(targetType, targetId, page, size));
    }

    @PostMapping
    public R<Review> publish(@Valid @RequestBody ReviewSaveRequest req) {
        return R.ok(reviewService.publish(uid(), req));
    }

    @GetMapping("/my")
    public R<List<Review>> my() {
        return R.ok(reviewService.my(uid()));
    }
}

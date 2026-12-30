package com.tourism.content.service;

import com.tourism.content.dto.ReviewSaveRequest;
import com.tourism.content.entity.Review;

import java.util.List;
import java.util.Map;

/** 评价晒单服务。 */
public interface ReviewService {

    Review publish(Long userId, ReviewSaveRequest req);

    /** 某对象的评价列表（已展示的） */
    Map<String, Object> list(String targetType, Long targetId, int page, int size);

    /** 我的评价 */
    List<Review> my(Long userId);

    /** 管理员：评价列表（含隐藏） */
    List<Review> adminList(String targetType, Long targetId, Integer status);

    /** 商家/管理员回复 */
    Review reply(Long id, String operator, String reply);

    /** 隐藏评价（违规） */
    void hide(Long id, String operator, String reason);
}

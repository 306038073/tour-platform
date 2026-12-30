package com.tourism.content.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.tourism.common.exception.BizException;
import com.tourism.content.dto.ReviewSaveRequest;
import com.tourism.content.entity.ContentAudit;
import com.tourism.content.entity.Review;
import com.tourism.content.mapper.ContentAuditMapper;
import com.tourism.content.mapper.ReviewMapper;
import com.tourism.content.service.ReviewService;
import com.tourism.content.service.SensitiveWordService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 评价实现。 */
@Service
public class ReviewServiceImpl implements ReviewService {

    private final ReviewMapper mapper;
    private final SensitiveWordService sensitive;
    private final ContentAuditMapper auditMapper;

    public ReviewServiceImpl(ReviewMapper mapper, SensitiveWordService sensitive, ContentAuditMapper auditMapper) {
        this.mapper = mapper;
        this.sensitive = sensitive;
        this.auditMapper = auditMapper;
    }

    @Override
    public Review publish(Long userId, ReviewSaveRequest req) {
        String tt = req.getTargetType() == null ? "SCENIC" : req.getTargetType().trim().toUpperCase();
        if (!List.of("SCENIC", "SPOT", "FOOD", "LODGING").contains(tt)) {
            throw new BizException(400, "评价对象类型只支持 SCENIC/SPOT/FOOD/LODGING");
        }
        SensitiveWordService.CheckResult chk = sensitive.check(req.getContent());
        if (chk.blocked) {
            throw new BizException(400, "评价包含敏感词「" + chk.blockedWord + "」，请修改后再发布");
        }
        // 同一用户对同一对象同一订单只能评一次
        LambdaQueryWrapper<Review> dupQ = new LambdaQueryWrapper<Review>()
                .eq(Review::getUserId, userId).eq(Review::getTargetType, tt).eq(Review::getTargetId, req.getTargetId());
        if (req.getOrderNo() == null || req.getOrderNo().isBlank()) {
            dupQ.isNull(Review::getOrderNo);
        } else {
            dupQ.eq(Review::getOrderNo, req.getOrderNo());
        }
        Long dup = mapper.selectCount(dupQ);
        if (dup != null && dup > 0) {
            throw new BizException(400, "你已经评价过这个对象了");
        }
        Review r = new Review();
        r.setUserId(userId);
        r.setTargetType(tt);
        r.setTargetId(req.getTargetId());
        r.setOrderNo(req.getOrderNo());
        r.setRating(req.getRating());
        r.setContent(req.getContent().trim());
        r.setImages(req.getImages());
        r.setTags(req.getTags());
        r.setStatus(1);
        mapper.insert(r);
        return mapper.selectById(r.getId());
    }

    @Override
    public Map<String, Object> list(String targetType, Long targetId, int page, int size) {
        String tt = targetType == null ? "SCENIC" : targetType.trim().toUpperCase();
        LambdaQueryWrapper<Review> q = new LambdaQueryWrapper<Review>()
                .eq(Review::getTargetType, tt).eq(Review::getTargetId, targetId).eq(Review::getStatus, 1);
        int p = Math.max(1, page);
        int sz = Math.min(50, Math.max(1, size));
        long total = mapper.selectCount(q);
        List<Review> all = mapper.selectList(q);
        double avg = all.isEmpty() ? 0 : all.stream().mapToInt(Review::getRating).average().orElse(0);
        q.orderByDesc(Review::getId);
        q.last("LIMIT " + ((p - 1) * sz) + "," + sz);
        List<Review> list = mapper.selectList(q);
        list.forEach(this::label);
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("page", p);
        res.put("size", sz);
        res.put("total", total);
        res.put("avgRating", Math.round(avg * 10) / 10.0);
        res.put("records", list);
        return res;
    }

    @Override
    public List<Review> my(Long userId) {
        List<Review> list = mapper.selectList(new LambdaQueryWrapper<Review>().eq(Review::getUserId, userId).orderByDesc(Review::getId));
        list.forEach(this::label);
        return list;
    }

    @Override
    public List<Review> adminList(String targetType, Long targetId, Integer status) {
        List<Review> list = mapper.selectList(new LambdaQueryWrapper<Review>()
                .eq(targetType != null && !targetType.isBlank(), Review::getTargetType, targetType == null ? null : targetType.toUpperCase())
                .eq(targetId != null, Review::getTargetId, targetId)
                .eq(status != null, Review::getStatus, status)
                .orderByDesc(Review::getId));
        list.forEach(this::label);
        return list;
    }

    @Override
    public Review reply(Long id, String operator, String reply) {
        Review r = mapper.selectById(id);
        if (r == null) throw new BizException(404, "评价不存在");
        r.setReply(reply);
        r.setReplyTime(LocalDateTime.now());
        mapper.updateById(r);
        return mapper.selectById(id);
    }

    @Override
    public void hide(Long id, String operator, String reason) {
        Review r = mapper.selectById(id);
        if (r == null) throw new BizException(404, "评价不存在");
        r.setStatus(3);
        mapper.updateById(r);
        ContentAudit a = new ContentAudit();
        a.setTargetType("REVIEW");
        a.setTargetId(id);
        a.setAction("HIDE");
        a.setReason(reason);
        a.setAuditor(operator);
        auditMapper.insert(a);
    }

    private void label(Review r) {
        r.setStatusLabel(r.getStatus() == 1 ? "展示中" : r.getStatus() == 3 ? "已隐藏" : "待审核");
    }
}

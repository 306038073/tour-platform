package com.tourism.content.controller;

import com.tourism.common.exception.BizException;
import com.tourism.common.result.R;
import com.tourism.common.security.UserContext;
import com.tourism.content.dto.AuditRequest;
import com.tourism.content.dto.ComplaintSaveRequest;
import com.tourism.content.dto.ReplyRequest;
import com.tourism.content.entity.Comment;
import com.tourism.content.entity.Complaint;
import com.tourism.content.entity.ContentAudit;
import com.tourism.content.entity.Review;
import com.tourism.content.entity.TravelNote;
import com.tourism.content.mapper.CommentMapper;
import com.tourism.content.mapper.TravelNoteMapper;
import com.tourism.content.service.AuditService;
import com.tourism.content.service.CommentService;
import com.tourism.content.service.ComplaintService;
import com.tourism.content.service.ReviewService;
import com.tourism.content.service.SensitiveWordService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 管理端内容接口（/api/v1/content/admin/**，ADMIN）。 */
@RestController
@RequestMapping("/api/v1/content/admin")
public class AdminContentController {

    private final AuditService auditService;
    private final ReviewService reviewService;
    private final ComplaintService complaintService;
    private final CommentService commentService;
    private final SensitiveWordService sensitiveService;
    private final TravelNoteMapper noteMapper;
    private final CommentMapper commentMapper;

    public AdminContentController(AuditService auditService, ReviewService reviewService, ComplaintService complaintService,
                                  CommentService commentService, SensitiveWordService sensitiveService,
                                  TravelNoteMapper noteMapper, CommentMapper commentMapper) {
        this.auditService = auditService;
        this.reviewService = reviewService;
        this.complaintService = complaintService;
        this.commentService = commentService;
        this.sensitiveService = sensitiveService;
        this.noteMapper = noteMapper;
        this.commentMapper = commentMapper;
    }

    private String operator() {
        return "ADMIN-" + UserContext.userId();
    }

    // ---------- 游记审核 ----------
    @GetMapping("/note/list")
    public R<List<TravelNote>> noteList(@RequestParam(required = false) Integer status,
                                        @RequestParam(required = false) String type) {
        List<TravelNote> list = noteMapper.selectList(new LambdaQueryWrapper<TravelNote>()
                .eq(status != null, TravelNote::getStatus, status)
                .eq(type != null && !type.isBlank(), TravelNote::getType, type == null ? null : type.toUpperCase())
                .orderByDesc(TravelNote::getId));
        list.forEach(n -> n.setStatusLabel(com.tourism.content.service.impl.AuditServiceImpl.statusLabel(n.getStatus())));
        return R.ok(list);
    }

    @PostMapping("/note/{id}/approve")
    public R<TravelNote> approve(@PathVariable Long id, @RequestBody(required = false) AuditRequest req) {
        return R.ok(auditService.approveNote(id, operator(), req == null ? null : req.getReason()));
    }

    @PostMapping("/note/{id}/reject")
    public R<TravelNote> reject(@PathVariable Long id, @RequestBody(required = false) AuditRequest req) {
        return R.ok(auditService.rejectNote(id, operator(), req == null ? "" : req.getReason()));
    }

    @PostMapping("/note/{id}/offline")
    public R<TravelNote> offline(@PathVariable Long id, @RequestBody(required = false) AuditRequest req) {
        return R.ok(auditService.offlineNote(id, operator(), req == null ? null : req.getReason()));
    }

    @GetMapping("/note/{id}/history")
    public R<List<ContentAudit>> history(@PathVariable Long id) {
        return R.ok(auditService.history("NOTE", id));
    }

    // ---------- 评价 ----------
    @GetMapping("/review/list")
    public R<List<Review>> reviews(@RequestParam(required = false) String targetType,
                                   @RequestParam(required = false) Long targetId,
                                   @RequestParam(required = false) Integer status) {
        return R.ok(reviewService.adminList(targetType, targetId, status));
    }

    @PostMapping("/review/{id}/reply")
    public R<Review> replyReview(@PathVariable Long id, @RequestBody Map<String, String> body) {
        return R.ok(reviewService.reply(id, operator(), body.get("reply")));
    }

    @PostMapping("/review/{id}/hide")
    public R<Void> hideReview(@PathVariable Long id, @RequestBody(required = false) AuditRequest req) {
        reviewService.hide(id, operator(), req == null ? null : req.getReason());
        return R.ok();
    }

    // ---------- 评论 ----------
    @GetMapping("/comment/list")
    public R<List<Comment>> comments(@RequestParam(required = false) String targetType, @RequestParam(required = false) Long targetId) {
        return R.ok(commentMapper.selectList(new LambdaQueryWrapper<Comment>()
                .eq(targetType != null && !targetType.isBlank(), Comment::getTargetType, targetType == null ? null : targetType.toUpperCase())
                .eq(targetId != null, Comment::getTargetId, targetId)
                .orderByDesc(Comment::getId)));
    }

    @PostMapping("/comment/{id}/hide")
    public R<Void> hideComment(@PathVariable Long id) {
        commentService.hide(id, operator());
        return R.ok();
    }

    // ---------- 投诉 ----------
    @GetMapping("/complaint/list")
    public R<List<Complaint>> complaints(@RequestParam(required = false) Integer status) {
        return R.ok(complaintService.adminList(status));
    }

    @PostMapping("/complaint/{id}/reply")
    public R<Complaint> replyComplaint(@PathVariable Long id, @Valid @RequestBody ReplyRequest req) {
        return R.ok(complaintService.reply(id, operator(), req.getReply(), req.getStatus()));
    }

    @GetMapping("/stats")
    public R<Map<String, Object>> stats() {
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("notePending", noteMapper.selectCount(new LambdaQueryWrapper<TravelNote>().eq(TravelNote::getStatus, 0)));
        res.put("noteApproved", noteMapper.selectCount(new LambdaQueryWrapper<TravelNote>().eq(TravelNote::getStatus, 1)));
        res.put("noteRejected", noteMapper.selectCount(new LambdaQueryWrapper<TravelNote>().eq(TravelNote::getStatus, 2)));
        res.put("complaint", complaintService.stats());
        return R.ok(res);
    }

    // ---------- 敏感词 ----------
    @GetMapping("/sensitive/list")
    public R<List<String>> words() {
        return R.ok(sensitiveService.allWords());
    }

    @PostMapping("/sensitive/add")
    public R<Void> addWord(@RequestBody Map<String, Object> body) {
        Object w = body.get("word");
        if (w == null || String.valueOf(w).isBlank()) throw new BizException(400, "敏感词不能为空");
        Integer level = body.get("level") == null ? 1 : Integer.valueOf(String.valueOf(body.get("level")));
        sensitiveService.add(String.valueOf(w), level);
        return R.ok();
    }

    @PostMapping("/sensitive/remove/{id}")
    public R<Void> removeWord(@PathVariable Long id) {
        sensitiveService.remove(id);
        return R.ok();
    }
}

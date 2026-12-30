package com.tourism.content.controller;

import com.tourism.common.exception.BizException;
import com.tourism.common.result.R;
import com.tourism.common.security.UserContext;
import com.tourism.content.dto.CommentSaveRequest;
import com.tourism.content.entity.Comment;
import com.tourism.content.service.CommentService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 评论接口（/api/v1/content/comment）。 */
@RestController
@RequestMapping("/api/v1/content/comment")
public class CommentController {

    private final CommentService commentService;

    public CommentController(CommentService commentService) {
        this.commentService = commentService;
    }

    private Long uid() {
        Long id = UserContext.userId();
        if (id == null) throw new BizException(401, "请先登录");
        return id;
    }

    /** 公开：某对象的评论列表 */
    @GetMapping
    public R<List<Comment>> list(@RequestParam String targetType, @RequestParam Long targetId) {
        return R.ok(commentService.list(targetType, targetId));
    }

    @PostMapping
    public R<Comment> publish(@Valid @RequestBody CommentSaveRequest req) {
        return R.ok(commentService.publish(uid(), req));
    }

    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        commentService.delete(id, uid(), UserContext.isAdmin());
        return R.ok();
    }
}

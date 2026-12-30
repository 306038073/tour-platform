package com.tourism.content.service;

import com.tourism.content.dto.CommentSaveRequest;
import com.tourism.content.entity.Comment;

import java.util.List;

/** 评论服务。 */
public interface CommentService {

    /** 发表评论（需敏感词校验；targetType=NOTE/GUIDE 时同步游记 commentCount） */
    Comment publish(Long userId, CommentSaveRequest req);

    /** 某对象的评论列表（已隐藏的不返回） */
    List<Comment> list(String targetType, Long targetId);

    /** 删除自己的评论（管理员可删任意） */
    void delete(Long id, Long userId, boolean admin);

    /** 隐藏评论（管理员，status=3） */
    void hide(Long id, String operator);
}

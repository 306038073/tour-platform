package com.tourism.content.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.tourism.common.exception.BizException;
import com.tourism.content.dto.CommentSaveRequest;
import com.tourism.content.entity.Comment;
import com.tourism.content.entity.ContentAudit;
import com.tourism.content.entity.TravelNote;
import com.tourism.content.mapper.CommentMapper;
import com.tourism.content.mapper.ContentAuditMapper;
import com.tourism.content.mapper.TravelNoteMapper;
import com.tourism.content.service.CommentService;
import com.tourism.content.service.SensitiveWordService;
import org.springframework.stereotype.Service;

import java.util.List;

/** 评论实现。 */
@Service
public class CommentServiceImpl implements CommentService {

    private final CommentMapper mapper;
    private final TravelNoteMapper noteMapper;
    private final ContentAuditMapper auditMapper;
    private final SensitiveWordService sensitive;

    public CommentServiceImpl(CommentMapper mapper, TravelNoteMapper noteMapper, ContentAuditMapper auditMapper, SensitiveWordService sensitive) {
        this.mapper = mapper;
        this.noteMapper = noteMapper;
        this.auditMapper = auditMapper;
        this.sensitive = sensitive;
    }

    @Override
    public Comment publish(Long userId, CommentSaveRequest req) {
        String tt = req.getTargetType().trim().toUpperCase();
        if (!List.of("NOTE", "GUIDE", "REVIEW", "SCENIC", "SPOT", "FOOD", "LODGING").contains(tt)) {
            throw new BizException(400, "不支持的评论对象类型: " + req.getTargetType());
        }
        SensitiveWordService.CheckResult chk = sensitive.check(req.getContent());
        if (chk.blocked) {
            throw new BizException(400, "评论包含敏感词「" + chk.blockedWord + "」，请修改后再发布");
        }
        if ("NOTE".equals(tt) || "GUIDE".equals(tt)) {
            TravelNote n = noteMapper.selectById(req.getTargetId());
            if (n == null || n.getStatus() != 1) throw new BizException(404, "游记不存在或未公开");
        }
        Comment c = new Comment();
        c.setTargetType(tt);
        c.setTargetId(req.getTargetId());
        c.setUserId(userId);
        c.setParentId(req.getParentId());
        c.setContent(req.getContent().trim());
        c.setStatus(1);
        mapper.insert(c);
        if ("NOTE".equals(tt) || "GUIDE".equals(tt)) {
            noteMapper.update(null, new LambdaUpdateWrapper<TravelNote>()
                    .eq(TravelNote::getId, req.getTargetId()).setSql("comment_count = comment_count + 1"));
        }
        return mapper.selectById(c.getId());
    }

    @Override
    public List<Comment> list(String targetType, Long targetId) {
        return mapper.selectList(new LambdaQueryWrapper<Comment>()
                .eq(Comment::getTargetType, targetType.toUpperCase())
                .eq(Comment::getTargetId, targetId)
                .eq(Comment::getStatus, 1)
                .orderByAsc(Comment::getId));
    }

    @Override
    public void delete(Long id, Long userId, boolean admin) {
        Comment c = mapper.selectById(id);
        if (c == null) throw new BizException(404, "评论不存在");
        if (!admin && !c.getUserId().equals(userId)) throw new BizException(403, "只能删除自己的评论");
        if (c.getStatus() == 1) {
            mapper.update(null, new LambdaUpdateWrapper<Comment>().eq(Comment::getId, id).set(Comment::getStatus, 3));
        }
    }

    @Override
    public void hide(Long id, String operator) {
        Comment c = mapper.selectById(id);
        if (c == null) throw new BizException(404, "评论不存在");
        mapper.update(null, new LambdaUpdateWrapper<Comment>().eq(Comment::getId, id).set(Comment::getStatus, 3));
        ContentAudit a = new ContentAudit();
        a.setTargetType("COMMENT");
        a.setTargetId(id);
        a.setAction("HIDE");
        a.setAuditor(operator);
        auditMapper.insert(a);
    }
}

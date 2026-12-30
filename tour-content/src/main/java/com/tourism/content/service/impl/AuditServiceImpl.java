package com.tourism.content.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.tourism.common.exception.BizException;
import com.tourism.content.entity.ContentAudit;
import com.tourism.content.entity.TravelNote;
import com.tourism.content.feign.UserNotifyClient;
import com.tourism.content.mapper.ContentAuditMapper;
import com.tourism.content.mapper.TravelNoteMapper;
import com.tourism.content.service.AuditService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** 审核实现。审核结果通过 Feign 通知 tour-user 发站内信（失败不影响主流程）。 */
@Service
public class AuditServiceImpl implements AuditService {

    private static final Logger log = LoggerFactory.getLogger(AuditServiceImpl.class);
    public static final int ERR_AUDIT_STATUS = 40501;

    private final TravelNoteMapper noteMapper;
    private final ContentAuditMapper auditMapper;
    private final UserNotifyClient notifyClient;

    public AuditServiceImpl(TravelNoteMapper noteMapper, ContentAuditMapper auditMapper, UserNotifyClient notifyClient) {
        this.noteMapper = noteMapper;
        this.auditMapper = auditMapper;
        this.notifyClient = notifyClient;
    }

    @Override
    public void logSubmit(String targetType, Long targetId, Long userId) {
        ContentAudit a = new ContentAudit();
        a.setTargetType(targetType);
        a.setTargetId(targetId);
        a.setAction("SUBMIT");
        a.setAuditor("user-" + (userId == null ? "?" : userId));
        auditMapper.insert(a);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public TravelNote approveNote(Long noteId, String operator, String reason) {
        TravelNote note = mustFind(noteId);
        if (note.getStatus() != 0) {
            throw new BizException(ERR_AUDIT_STATUS, "该内容当前不是待审核状态（" + statusLabel(note.getStatus()) + "）");
        }
        note.setStatus(1);
        note.setRejectReason(null);
        noteMapper.updateById(note);
        writeAudit("NOTE", noteId, "APPROVE", operator, reason);
        notify(note.getUserId(), "你的游记已通过审核", "《" + note.getTitle() + "》已通过审核并公开展示");
        return labelled(noteMapper.selectById(noteId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public TravelNote rejectNote(Long noteId, String operator, String reason) {
        TravelNote note = mustFind(noteId);
        if (note.getStatus() != 0) {
            throw new BizException(ERR_AUDIT_STATUS, "该内容当前不是待审核状态（" + statusLabel(note.getStatus()) + "）");
        }
        if (reason == null || reason.isBlank()) {
            throw new BizException(400, "驳回必须填写原因");
        }
        note.setStatus(2);
        note.setRejectReason(reason.trim());
        noteMapper.updateById(note);
        writeAudit("NOTE", noteId, "REJECT", operator, reason);
        notify(note.getUserId(), "你的游记未通过审核", "《" + note.getTitle() + "》被驳回，原因：" + reason);
        return labelled(noteMapper.selectById(noteId));
    }

    @Override
    public TravelNote offlineNote(Long noteId, String operator, String reason) {
        TravelNote note = mustFind(noteId);
        if (note.getStatus() != 1) {
            throw new BizException(ERR_AUDIT_STATUS, "只有已通过的内容可以下线");
        }
        note.setStatus(3);
        note.setRejectReason(reason);
        noteMapper.updateById(note);
        writeAudit("NOTE", noteId, "OFFLINE", operator, reason);
        return labelled(noteMapper.selectById(noteId));
    }

    @Override
    public List<ContentAudit> history(String targetType, Long targetId) {
        return auditMapper.selectList(new LambdaQueryWrapper<ContentAudit>()
                .eq(ContentAudit::getTargetType, targetType).eq(ContentAudit::getTargetId, targetId)
                .orderByAsc(ContentAudit::getId));
    }

    private void writeAudit(String targetType, Long targetId, String action, String operator, String reason) {
        ContentAudit a = new ContentAudit();
        a.setTargetType(targetType);
        a.setTargetId(targetId);
        a.setAction(action);
        a.setReason(reason);
        a.setAuditor(operator);
        auditMapper.insert(a);
    }

    private void notify(Long userId, String title, String content) {
        try {
            notifyClient.notify(java.util.Map.of("userId", userId, "title", title, "content", content, "type", "CONTENT"));
        } catch (Exception e) {
            log.warn("发送站内信失败（不影响审核）: {}", e.getMessage());
        }
    }

    private TravelNote labelled(TravelNote n) {
        if (n != null) n.setStatusLabel(statusLabel(n.getStatus()));
        return n;
    }

    private TravelNote mustFind(Long id) {
        TravelNote n = noteMapper.selectById(id);
        if (n == null) throw new BizException(404, "内容不存在");
        return n;
    }

    public static String statusLabel(Integer s) {
        if (s == null) return "未知";
        return switch (s) {
            case 0 -> "待审核";
            case 1 -> "已通过";
            case 2 -> "已驳回";
            case 3 -> "已下线";
            default -> "未知";
        };
    }
}

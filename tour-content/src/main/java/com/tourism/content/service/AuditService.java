package com.tourism.content.service;

import com.tourism.content.entity.TravelNote;

/** 游记审核服务（含审核流水 + 审核后通知）。 */
public interface AuditService {

    /** 游记送审（创建后 status=0 时写入 SUBMIT 流水） */
    void logSubmit(String targetType, Long targetId, Long userId);

    /** 审核通过（NOTE） */
    TravelNote approveNote(Long noteId, String operator, String reason);

    /** 审核驳回（NOTE）：带原因 */
    TravelNote rejectNote(Long noteId, String operator, String reason);

    /** 下线已通过的内容 */
    TravelNote offlineNote(Long noteId, String operator, String reason);

    /** 审核流水 */
    java.util.List<com.tourism.content.entity.ContentAudit> history(String targetType, Long targetId);
}

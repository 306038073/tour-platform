package com.tourism.content.service;

import com.tourism.content.dto.NoteSaveRequest;
import com.tourism.content.entity.TravelNote;

import java.util.List;
import java.util.Map;

/** 游记/攻略服务。 */
public interface NoteService {

    /** 发布（敏感词拦截 → 待审核；auto-audit=true 时自动通过/驳回） */
    TravelNote publish(Long userId, NoteSaveRequest req);

    /** 我的游记（含各状态） */
    List<TravelNote> myNotes(Long userId, String type);

    /** 已通过游记列表（公开，可按 type/scenicId/tag/关键词过滤，分页） */
    Map<String, Object> publicList(String type, Long scenicId, String tag, String keyword, String sort, int page, int size);

    /** 游记详情（已通过所有人可看；待审核/驳回仅作者本人可看） */
    TravelNote detail(Long id, Long userId, boolean admin);

    /** 点赞/取消点赞（幂等；返回最新 likeCount 与是否已赞） */
    Map<String, Object> toggleLike(Long id, Long userId);

    /** 修改（作者本人，修改后回到待审核） */
    TravelNote update(Long userId, NoteSaveRequest req);

    /** 删除（作者本人或管理员，软删） */
    void delete(Long id, Long userId, boolean admin);
}

package com.tourism.content.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.tourism.common.exception.BizException;
import com.tourism.content.dto.NoteSaveRequest;
import com.tourism.content.entity.ContentLike;
import com.tourism.content.entity.TravelNote;
import com.tourism.content.mapper.ContentLikeMapper;
import com.tourism.content.mapper.TravelNoteMapper;
import com.tourism.content.service.AuditService;
import com.tourism.content.service.NoteService;
import com.tourism.content.service.SensitiveWordService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 游记实现。 */
@Service
public class NoteServiceImpl implements NoteService {

    private final TravelNoteMapper noteMapper;
    private final ContentLikeMapper likeMapper;
    private final SensitiveWordService sensitive;
    private final AuditService auditService;

    @Value("${content.auto-audit:false}")
    private boolean autoAudit;

    public NoteServiceImpl(TravelNoteMapper noteMapper, ContentLikeMapper likeMapper,
                           SensitiveWordService sensitive, AuditService auditService) {
        this.noteMapper = noteMapper;
        this.likeMapper = likeMapper;
        this.sensitive = sensitive;
        this.auditService = auditService;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public TravelNote publish(Long userId, NoteSaveRequest req) {
        String type = (req.getType() == null || req.getType().isBlank()) ? "NOTE" : req.getType().trim().toUpperCase();
        if (!List.of("NOTE", "GUIDE").contains(type)) {
            throw new BizException(400, "内容类型只支持 NOTE（游记）或 GUIDE（攻略）");
        }
        // 敏感词检测（标题+摘要+正文）
        SensitiveWordService.CheckResult chk = sensitive.check(req.getTitle() + " " + (req.getSummary() == null ? "" : req.getSummary()) + " " + req.getContent());
        if (chk.blocked) {
            throw new BizException(400, "内容包含敏感词「" + chk.blockedWord + "」，请修改后再发布");
        }
        TravelNote n = new TravelNote();
        n.setType(type);
        n.setUserId(userId);
        n.setTitle(req.getTitle().trim());
        n.setCoverUrl(req.getCoverUrl());
        n.setSummary(req.getSummary());
        n.setContent(req.getContent());
        n.setImages(req.getImages());
        n.setScenicId(req.getScenicId());
        n.setSpotId(req.getSpotId());
        n.setTags(req.getTags());
        n.setDays(req.getDays());
        n.setStatus(0);
        n.setViewCount(0);
        n.setLikeCount(0);
        n.setFavoriteCount(0);
        n.setCommentCount(0);
        n.setCreateBy(userId);
        noteMapper.insert(n);
        auditService.logSubmit("NOTE", n.getId(), userId);
        if (autoAudit) {
            try {
                auditService.approveNote(n.getId(), "AUTO", "自动审核通过（敏感词库未命中）");
            } catch (Exception ignore) {
            }
        }
        return fill(noteMapper.selectById(n.getId()));
    }

    @Override
    public List<TravelNote> myNotes(Long userId, String type) {
        List<TravelNote> list = noteMapper.selectList(new LambdaQueryWrapper<TravelNote>()
                .eq(TravelNote::getUserId, userId)
                .eq(type != null && !type.isBlank(), TravelNote::getType, type == null ? null : type.toUpperCase())
                .orderByDesc(TravelNote::getId));
        list.forEach(this::fill);
        return list;
    }

    @Override
    public Map<String, Object> publicList(String type, Long scenicId, String tag, String keyword, String sort, int page, int size) {
        LambdaQueryWrapper<TravelNote> q = new LambdaQueryWrapper<TravelNote>()
                .eq(TravelNote::getStatus, 1)
                .eq(type != null && !type.isBlank(), TravelNote::getType, type == null ? null : type.toUpperCase())
                .eq(scenicId != null, TravelNote::getScenicId, scenicId);
        if (tag != null && !tag.isBlank()) {
            q.like(TravelNote::getTags, tag.trim());
        }
        if (keyword != null && !keyword.isBlank()) {
            String k = keyword.trim();
            q.and(w -> w.like(TravelNote::getTitle, k).or().like(TravelNote::getSummary, k).or().like(TravelNote::getContent, k));
        }
        String s = sort == null ? "latest" : sort.trim().toLowerCase();
        switch (s) {
            case "hot" -> q.orderByDesc(TravelNote::getLikeCount).orderByDesc(TravelNote::getViewCount);
            case "views" -> q.orderByDesc(TravelNote::getViewCount);
            default -> q.orderByDesc(TravelNote::getId);
        }
        int p = Math.max(1, page);
        int sz = Math.min(50, Math.max(1, size));
        long total = noteMapper.selectCount(q);
        q.last("LIMIT " + ((p - 1) * sz) + "," + sz);
        List<TravelNote> list = noteMapper.selectList(q);
        list.forEach(this::fill);
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("page", p);
        res.put("size", sz);
        res.put("total", total);
        res.put("records", list);
        return res;
    }

    @Override
    public TravelNote detail(Long id, Long userId, boolean admin) {
        TravelNote n = mustFind(id);
        boolean visible = n.getStatus() == 1;
        if (!visible && !admin && (userId == null || !n.getUserId().equals(userId))) {
            throw new BizException(403, "该内容暂未公开");
        }
        // 浏览数 +1（已通过的才计数；作者/管理员看也加，简单实现）
        if (visible) {
            noteMapper.update(null, new LambdaUpdateWrapper<TravelNote>()
                    .eq(TravelNote::getId, id).setSql("view_count = view_count + 1"));
            n.setViewCount(n.getViewCount() + 1);
        }
        fill(n);
        if (userId != null) {
            n.setLiked(liked(id, userId));
        }
        return n;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> toggleLike(Long id, Long userId) {
        TravelNote n = mustFind(id);
        if (n.getStatus() != 1) {
            throw new BizException(400, "该内容未公开，不能点赞");
        }
        ContentLike exist = likeMapper.selectOne(new LambdaQueryWrapper<ContentLike>()
                .eq(ContentLike::getTargetType, "NOTE").eq(ContentLike::getTargetId, id).eq(ContentLike::getUserId, userId).last("LIMIT 1"));
        boolean nowLiked;
        if (exist == null) {
            // 兜底：清掉历史软删的同键记录，避免唯一索引 uk_like 冲突
            likeMapper.physicalDelete("NOTE", id, userId);
            ContentLike l = new ContentLike();
            l.setTargetType("NOTE");
            l.setTargetId(id);
            l.setUserId(userId);
            likeMapper.insert(l);
            noteMapper.update(null, new LambdaUpdateWrapper<TravelNote>().eq(TravelNote::getId, id).setSql("like_count = like_count + 1"));
            nowLiked = true;
        } else {
            // 物理删除（点赞/取消不是审计数据）：用 SQL 直接删，避免逻辑删除残留占用唯一索引
            likeMapper.physicalDelete("NOTE", id, userId);
            noteMapper.update(null, new LambdaUpdateWrapper<TravelNote>().eq(TravelNote::getId, id).apply("like_count > 0").setSql("like_count = like_count - 1"));
            nowLiked = false;
        }
        TravelNote fresh = noteMapper.selectById(id);
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("liked", nowLiked);
        res.put("likeCount", fresh.getLikeCount());
        return res;
    }

    @Override
    public TravelNote update(Long userId, NoteSaveRequest req) {
        if (req.getId() == null) throw new BizException(400, "缺少 id");
        TravelNote n = mustFind(req.getId());
        if (!n.getUserId().equals(userId)) throw new BizException(400, "只能修改自己的内容");
        SensitiveWordService.CheckResult chk = sensitive.check(req.getTitle() + " " + (req.getSummary() == null ? "" : req.getSummary()) + " " + req.getContent());
        if (chk.blocked) {
            throw new BizException(400, "内容包含敏感词「" + chk.blockedWord + "」，请修改后再提交");
        }
        n.setTitle(req.getTitle().trim());
        n.setSummary(req.getSummary());
        n.setContent(req.getContent());
        n.setImages(req.getImages());
        n.setCoverUrl(req.getCoverUrl());
        n.setTags(req.getTags());
        n.setDays(req.getDays());
        n.setScenicId(req.getScenicId());
        n.setSpotId(req.getSpotId());
        n.setType(req.getType() == null || req.getType().isBlank() ? n.getType() : req.getType().trim().toUpperCase());
        n.setStatus(0); // 修改后重新送审
        n.setRejectReason(null);
        n.setUpdateBy(userId);
        noteMapper.updateById(n);
        auditService.logSubmit("NOTE", n.getId(), userId);
        return fill(noteMapper.selectById(n.getId()));
    }

    @Override
    public void delete(Long id, Long userId, boolean admin) {
        TravelNote n = mustFind(id);
        if (!admin && !n.getUserId().equals(userId)) throw new BizException(403, "只能删除自己的内容");
        noteMapper.deleteById(id);
    }

    private boolean liked(Long noteId, Long userId) {
        Long c = likeMapper.selectCount(new LambdaQueryWrapper<ContentLike>()
                .eq(ContentLike::getTargetType, "NOTE").eq(ContentLike::getTargetId, noteId).eq(ContentLike::getUserId, userId));
        return c != null && c > 0;
    }

    private TravelNote mustFind(Long id) {
        TravelNote n = noteMapper.selectById(id);
        if (n == null) throw new BizException(404, "内容不存在");
        return n;
    }

    private TravelNote fill(TravelNote n) {
        if (n == null) return null;
        n.setStatusLabel(AuditServiceImpl.statusLabel(n.getStatus()));
        return n;
    }
}

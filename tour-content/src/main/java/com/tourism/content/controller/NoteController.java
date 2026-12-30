package com.tourism.content.controller;

import com.tourism.common.exception.BizException;
import com.tourism.common.result.R;
import com.tourism.common.security.UserContext;
import com.tourism.content.dto.NoteSaveRequest;
import com.tourism.content.entity.TravelNote;
import com.tourism.content.service.NoteService;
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

import java.util.List;
import java.util.Map;

/** 游记/攻略接口（/api/v1/content/note/**）。 */
@RestController
@RequestMapping("/api/v1/content/note")
public class NoteController {

    private final NoteService noteService;

    public NoteController(NoteService noteService) {
        this.noteService = noteService;
    }

    private Long uid() {
        Long id = UserContext.userId();
        if (id == null) throw new BizException(401, "请先登录");
        return id;
    }

    /** 公开：已通过游记列表 */
    @GetMapping
    public R<Map<String, Object>> list(@RequestParam(required = false) String type,
                                       @RequestParam(required = false) Long scenicId,
                                       @RequestParam(required = false) String tag,
                                       @RequestParam(required = false) String keyword,
                                       @RequestParam(required = false, defaultValue = "latest") String sort,
                                       @RequestParam(defaultValue = "1") int page,
                                       @RequestParam(defaultValue = "10") int size) {
        return R.ok(noteService.publicList(type, scenicId, tag, keyword, sort, page, size));
    }

    /** 公开：游记详情（待审核/驳回仅作者可看） */
    @GetMapping("/{id}")
    public R<TravelNote> detail(@PathVariable Long id) {
        return R.ok(noteService.detail(id, UserContext.userId(), UserContext.isAdmin()));
    }

    /** 发布游记（登录后；敏感词拦截，默认进待审核） */
    @PostMapping
    public R<TravelNote> publish(@Valid @RequestBody NoteSaveRequest req) {
        return R.ok(noteService.publish(uid(), req));
    }

    @PutMapping
    public R<TravelNote> update(@Valid @RequestBody NoteSaveRequest req) {
        return R.ok(noteService.update(uid(), req));
    }

    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        noteService.delete(id, uid(), UserContext.isAdmin());
        return R.ok();
    }

    /** 我的游记（所有状态） */
    @GetMapping("/my")
    public R<List<TravelNote>> my(@RequestParam(required = false) String type) {
        return R.ok(noteService.myNotes(uid(), type));
    }

    /** 点赞/取消点赞 */
    @PostMapping("/{id}/like")
    public R<Map<String, Object>> like(@PathVariable Long id) {
        return R.ok(noteService.toggleLike(id, uid()));
    }
}

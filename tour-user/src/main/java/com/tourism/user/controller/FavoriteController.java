package com.tourism.user.controller;

import com.tourism.common.result.R;
import com.tourism.common.security.UserContext;
import com.tourism.user.dto.FavoriteRequest;
import com.tourism.user.entity.UserFavorite;
import com.tourism.user.service.FavoriteService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 用户收藏接口（路径：/api/v1/user/favorite...）。 */
@RestController
@RequestMapping("/api/v1/user/favorite")
public class FavoriteController {

    private final FavoriteService favoriteService;

    public FavoriteController(FavoriteService favoriteService) {
        this.favoriteService = favoriteService;
    }

    /** 添加收藏（幂等） */
    @PostMapping
    public R<Void> add(@Valid @RequestBody FavoriteRequest req) {
        favoriteService.add(UserContext.userId(), req.getTargetType(), req.getTargetId());
        return R.ok();
    }

    /** 取消收藏（幂等） */
    @DeleteMapping
    public R<Void> remove(@Valid @RequestBody FavoriteRequest req) {
        favoriteService.remove(UserContext.userId(), req.getTargetType(), req.getTargetId());
        return R.ok();
    }

    /** 我的收藏列表（targetType 可选） */
    @GetMapping("/list")
    public R<List<UserFavorite>> list(@RequestParam(required = false) String targetType) {
        return R.ok(favoriteService.list(UserContext.userId(), targetType));
    }
}

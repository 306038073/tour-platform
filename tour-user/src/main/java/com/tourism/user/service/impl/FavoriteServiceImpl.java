package com.tourism.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.tourism.common.exception.BizException;
import com.tourism.user.entity.UserFavorite;
import com.tourism.user.mapper.UserFavoriteMapper;
import com.tourism.user.service.FavoriteService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 收藏服务实现（幂等：重复收藏/重复取消都不报错）。
 */
@Service
public class FavoriteServiceImpl implements FavoriteService {

    private static final int ERR_BAD_TYPE = 10007;
    private static final java.util.Set<String> TYPES = java.util.Set.of("spot", "guide", "note", "homestay", "pack");

    private final UserFavoriteMapper favoriteMapper;

    public FavoriteServiceImpl(UserFavoriteMapper favoriteMapper) {
        this.favoriteMapper = favoriteMapper;
    }

    @Override
    public void add(Long userId, String targetType, Long targetId) {
        checkType(targetType);
        if (exists(userId, targetType, targetId)) {
            return;
        }
        UserFavorite f = new UserFavorite();
        f.setUserId(userId);
        f.setTargetType(targetType);
        f.setTargetId(targetId);
        f.setDeleted(0);
        try {
            favoriteMapper.insert(f);
        } catch (DuplicateKeyException e) {
            // 并发下唯一键冲突：说明已经收藏了，幂等处理
        }
    }

    @Override
    public void remove(Long userId, String targetType, Long targetId) {
        checkType(targetType);
        favoriteMapper.update(null, new LambdaUpdateWrapper<UserFavorite>()
                .eq(UserFavorite::getUserId, userId)
                .eq(UserFavorite::getTargetType, targetType)
                .eq(UserFavorite::getTargetId, targetId)
                .set(UserFavorite::getDeleted, 1));
    }

    @Override
    public List<UserFavorite> list(Long userId, String targetType) {
        LambdaQueryWrapper<UserFavorite> qw = new LambdaQueryWrapper<UserFavorite>()
                .eq(UserFavorite::getUserId, userId)
                .orderByDesc(UserFavorite::getCreateTime);
        if (targetType != null && !targetType.isBlank()) {
            checkType(targetType);
            qw.eq(UserFavorite::getTargetType, targetType);
        }
        return favoriteMapper.selectList(qw);
    }

    @Override
    public boolean exists(Long userId, String targetType, Long targetId) {
        Long n = favoriteMapper.selectCount(new LambdaQueryWrapper<UserFavorite>()
                .eq(UserFavorite::getUserId, userId)
                .eq(UserFavorite::getTargetType, targetType)
                .eq(UserFavorite::getTargetId, targetId));
        return n != null && n > 0;
    }

    private static void checkType(String type) {
        if (type == null || !TYPES.contains(type)) {
            throw new BizException(ERR_BAD_TYPE, "不支持的收藏类型：" + type);
        }
    }
}

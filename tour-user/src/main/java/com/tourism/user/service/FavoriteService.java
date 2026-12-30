package com.tourism.user.service;

import com.tourism.user.entity.UserFavorite;

import java.util.List;

/** 收藏服务接口：后续加“收藏分组/收藏夹”等扩展时在此接口扩充。 */
public interface FavoriteService {

    /** 收藏；已收藏则直接返回成功（幂等） */
    void add(Long userId, String targetType, Long targetId);

    /** 取消收藏；未收藏也返回成功（幂等） */
    void remove(Long userId, String targetType, Long targetId);

    /** 我的收藏列表（可按类型过滤，targetType 为空=全部） */
    List<UserFavorite> list(Long userId, String targetType);

    /** 是否已收藏 */
    boolean exists(Long userId, String targetType, Long targetId);
}

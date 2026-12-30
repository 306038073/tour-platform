package com.tourism.user.service;

import com.tourism.user.entity.UserNotify;

import java.util.List;
import java.util.Map;

/** 站内信服务。 */
public interface NotifyService {
    UserNotify send(Long userId, String title, String content, String type);

    List<UserNotify> list(Long userId, boolean onlyUnread);

    Map<String, Object> unreadCount(Long userId);

    void markRead(Long userId, Long notifyId);

    void markAllRead(Long userId);
}

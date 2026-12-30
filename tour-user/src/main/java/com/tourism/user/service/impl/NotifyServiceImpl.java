package com.tourism.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.tourism.user.entity.UserNotify;
import com.tourism.user.mapper.UserNotifyMapper;
import com.tourism.user.service.NotifyService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/** 站内信实现。 */
@Service
public class NotifyServiceImpl implements NotifyService {

    private final UserNotifyMapper mapper;

    public NotifyServiceImpl(UserNotifyMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public UserNotify send(Long userId, String title, String content, String type) {
        UserNotify n = new UserNotify();
        n.setUserId(userId);
        n.setTitle(title);
        n.setContent(content);
        n.setType(type == null ? "SYSTEM" : type);
        n.setIsRead(0);
        mapper.insert(n);
        return mapper.selectById(n.getId());
    }

    @Override
    public List<UserNotify> list(Long userId, boolean onlyUnread) {
        return mapper.selectList(new LambdaQueryWrapper<UserNotify>()
                .eq(UserNotify::getUserId, userId)
                .eq(onlyUnread, UserNotify::getIsRead, 0)
                .orderByDesc(UserNotify::getId));
    }

    @Override
    public Map<String, Object> unreadCount(Long userId) {
        Long c = mapper.selectCount(new LambdaQueryWrapper<UserNotify>()
                .eq(UserNotify::getUserId, userId).eq(UserNotify::getIsRead, 0));
        return Map.of("unread", c == null ? 0 : c);
    }

    @Override
    public void markRead(Long userId, Long notifyId) {
        mapper.update(null, new LambdaUpdateWrapper<UserNotify>()
                .eq(UserNotify::getId, notifyId).eq(UserNotify::getUserId, userId)
                .set(UserNotify::getIsRead, 1).set(UserNotify::getReadTime, LocalDateTime.now()));
    }

    @Override
    public void markAllRead(Long userId) {
        mapper.update(null, new LambdaUpdateWrapper<UserNotify>()
                .eq(UserNotify::getUserId, userId).eq(UserNotify::getIsRead, 0)
                .set(UserNotify::getIsRead, 1).set(UserNotify::getReadTime, LocalDateTime.now()));
    }
}

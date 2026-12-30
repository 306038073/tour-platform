package com.tourism.marketing.service;

import com.tourism.marketing.dto.GroupbuySaveRequest;
import com.tourism.marketing.dto.JoinRequest;
import com.tourism.marketing.entity.Groupbuy;
import com.tourism.marketing.entity.GroupbuyTeam;

import java.util.List;
import java.util.Map;

/** 拼团服务。 */
public interface GroupbuyService {

    List<Groupbuy> publicList();

    List<Groupbuy> adminList();

    Groupbuy save(GroupbuySaveRequest req);

    void delete(Long id);

    /** 发起/参团：teamId 为空=开新团；返回参数 {teamId, needMore, joinedCount, groupSize, orderNo} */
    Map<String, Object> join(Long userId, Long groupbuyId, JoinRequest req);

    /** 团详情（含成员） */
    GroupbuyTeam teamDetail(Long teamId);

    /** 进行中的团（拼团中） */
    List<GroupbuyTeam> activeTeams(Long groupbuyId);

    /** 我的团 */
    List<GroupbuyTeam> myTeams(Long userId);

    /** 定时：过期未成团 → 失败（释放库存占位） */
    int expireTeams();
}

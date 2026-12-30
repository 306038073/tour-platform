package com.tourism.marketing.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.tourism.common.exception.BizException;
import com.tourism.common.result.R;
import com.tourism.marketing.dto.GroupbuySaveRequest;
import com.tourism.marketing.dto.JoinRequest;
import com.tourism.marketing.entity.Groupbuy;
import com.tourism.marketing.entity.GroupbuyMember;
import com.tourism.marketing.entity.GroupbuyTeam;
import com.tourism.marketing.feign.OrderClient;
import com.tourism.marketing.mapper.GroupbuyMapper;
import com.tourism.marketing.mapper.GroupbuyMemberMapper;
import com.tourism.marketing.mapper.GroupbuyTeamMapper;
import com.tourism.marketing.service.GroupbuyService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 拼团实现。
 * <p>一个团 = 团长开团 + 若干人参团；成团人数达到 groupSize 时，团状态改 1（已成团）。
 * <p>简化：每人参团即调用 order 内部下单并支付（拼团价）拿到订单号；成团前订单存在，未成团由定时任务标记团失败。
 * 实际生产会把“未成团订单”置为待退款，这里是模拟支付，M5 里只做状态标记与统计。
 */
@Service
public class GroupbuyServiceImpl implements GroupbuyService {

    private static final Logger log = LoggerFactory.getLogger(GroupbuyServiceImpl.class);
    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final GroupbuyMapper mapper;
    private final GroupbuyTeamMapper teamMapper;
    private final GroupbuyMemberMapper memberMapper;
    private final OrderClient orderClient;

    public GroupbuyServiceImpl(GroupbuyMapper mapper, GroupbuyTeamMapper teamMapper, GroupbuyMemberMapper memberMapper, OrderClient orderClient) {
        this.mapper = mapper;
        this.teamMapper = teamMapper;
        this.memberMapper = memberMapper;
        this.orderClient = orderClient;
    }

    @Override
    public List<Groupbuy> publicList() {
        LocalDateTime now = LocalDateTime.now();
        return mapper.selectList(new LambdaQueryWrapper<Groupbuy>().eq(Groupbuy::getStatus, 1).ge(Groupbuy::getEndTime, now).orderByAsc(Groupbuy::getStartTime));
    }

    @Override
    public List<Groupbuy> adminList() {
        return mapper.selectList(new LambdaQueryWrapper<Groupbuy>().orderByDesc(Groupbuy::getId));
    }

    @Override
    public Groupbuy save(GroupbuySaveRequest req) {
        LocalDateTime start = parse(req.getStartTime(), "开始时间");
        LocalDateTime end = parse(req.getEndTime(), "结束时间");
        if (!end.isAfter(start)) throw new BizException(400, "结束时间必须晚于开始时间");
        if (req.getGroupPrice().compareTo(BigDecimal.ZERO) < 0) throw new BizException(400, "拼团价不能为负");
        Groupbuy g = new Groupbuy();
        g.setName(req.getName().trim());
        g.setTicketTypeId(req.getTicketTypeId());
        g.setGroupPrice(req.getGroupPrice());
        g.setGroupSize(req.getGroupSize() == null || req.getGroupSize() < 2 ? 2 : req.getGroupSize());
        g.setValidMinutes(req.getValidMinutes() == null || req.getValidMinutes() < 1 ? 30 : req.getValidMinutes());
        g.setTotalStock(req.getTotalStock() == null ? 100 : req.getTotalStock());
        g.setStartTime(start);
        g.setEndTime(end);
        g.setStatus(req.getStatus() == null ? 1 : req.getStatus());
        if (req.getId() != null) {
            Groupbuy old = mapper.selectById(req.getId());
            if (old == null) throw new BizException(404, "拼团活动不存在");
            g.setId(old.getId());
            g.setSold(old.getSold());
            mapper.updateById(g);
            return mapper.selectById(g.getId());
        }
        g.setSold(0);
        mapper.insert(g);
        return mapper.selectById(g.getId());
    }

    @Override
    public void delete(Long id) {
        mapper.deleteById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> join(Long userId, Long groupbuyId, JoinRequest req) {
        Groupbuy g = mapper.selectById(groupbuyId);
        if (g == null || g.getStatus() == null || g.getStatus() != 1) throw new BizException(404, "拼团活动不存在或已停用");
        LocalDateTime now = LocalDateTime.now();
        if (now.isBefore(g.getStartTime())) throw new BizException(40611, "拼团活动还未开始");
        if (now.isAfter(g.getEndTime())) throw new BizException(40612, "拼团活动已结束");

        GroupbuyTeam team;
        boolean leader;
        if (req.getTeamId() != null) {
            team = teamMapper.selectById(req.getTeamId());
            if (team == null || !team.getGroupbuyId().equals(groupbuyId)) throw new BizException(40613, "拼团团不存在");
            if (team.getStatus() != 0) throw new BizException(40614, "该团已" + (team.getStatus() == 1 ? "成团" : "失败") + "，不能参团");
            if (team.getExpireTime().isBefore(now)) throw new BizException(40615, "该团已过期");
            if (team.getJoinedCount() >= team.getGroupSize()) throw new BizException(40616, "该团人数已满");
            Long already = memberMapper.selectCount(new LambdaQueryWrapper<GroupbuyMember>().eq(GroupbuyMember::getTeamId, team.getId()).eq(GroupbuyMember::getUserId, userId));
            if (already != null && already > 0) throw new BizException(40617, "你已经在这个团里了");
            leader = false;
        } else {
            team = new GroupbuyTeam();
            team.setGroupbuyId(groupbuyId);
            team.setLeaderUserId(userId);
            team.setGroupSize(g.getGroupSize());
            team.setJoinedCount(0);
            team.setStatus(0);
            team.setExpireTime(now.plusMinutes(g.getValidMinutes()));
            teamMapper.insert(team);
            leader = true;
        }
        // 占用库存（原子：sold + 1 <= total_stock）
        int rows = mapper.update(null, new LambdaUpdateWrapper<Groupbuy>()
                .eq(Groupbuy::getId, groupbuyId).apply("sold + 1 <= total_stock").setSql("sold = sold + 1"));
        if (rows == 0) throw new BizException(40618, "拼团名额已抢完");

        // 调 order 内部下单并支付（拼团价）
        Map<String, Object> body = new HashMap<>();
        body.put("orderType", "TICKET");
        body.put("items", List.of(Map.of("bizId", g.getTicketTypeId(), "useDate", req.getUseDate(), "slot", req.getSlot() == null ? "ALL" : req.getSlot(), "quantity", 1)));
        body.put("contactName", req.getContactName());
        body.put("contactPhone", req.getContactPhone());
        body.put("remark", "拼团:" + g.getName());
        body.put("priceOverride", g.getGroupPrice());
        String orderNo;
        try {
            R<Map<String, Object>> r = orderClient.createAndPay(userId, body);
            if (r == null || r.getCode() != 200 || r.getData() == null) throw new IllegalStateException("order 返回失败: " + (r == null ? "null" : r.getMessage()));
            orderNo = String.valueOf(((Map<?, ?>) r.getData()).get("orderNo"));
        } catch (Exception e) {
            log.warn("拼团下单失败: {}", e.getMessage());
            mapper.update(null, new LambdaUpdateWrapper<Groupbuy>().eq(Groupbuy::getId, groupbuyId).apply("sold > 0").setSql("sold = sold - 1"));
            throw new BizException(40605, "拼团下单失败（库存/服务异常）：" + e.getMessage());
        }
        GroupbuyMember m = new GroupbuyMember();
        m.setTeamId(team.getId());
        m.setUserId(userId);
        m.setOrderNo(orderNo);
        m.setRole(leader ? "LEADER" : "MEMBER");
        memberMapper.insert(m);
        // 更新团人数；达到成团人数 → 成团
        teamMapper.update(null, new LambdaUpdateWrapper<GroupbuyTeam>().eq(GroupbuyTeam::getId, team.getId()).setSql("joined_count = joined_count + 1"));
        GroupbuyTeam fresh = teamMapper.selectById(team.getId());
        if (fresh.getJoinedCount() >= fresh.getGroupSize()) {
            teamMapper.update(null, new LambdaUpdateWrapper<GroupbuyTeam>().eq(GroupbuyTeam::getId, fresh.getId()).eq(GroupbuyTeam::getStatus, 0).set(GroupbuyTeam::getStatus, 1));
            fresh = teamMapper.selectById(team.getId());
        }
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("teamId", fresh.getId());
        res.put("orderNo", orderNo);
        res.put("joinedCount", fresh.getJoinedCount());
        res.put("groupSize", fresh.getGroupSize());
        res.put("status", fresh.getStatus());
        res.put("statusLabel", fresh.getStatus() == 1 ? "已成团" : "拼团中");
        res.put("needMore", Math.max(0, fresh.getGroupSize() - fresh.getJoinedCount()));
        res.put("expireTime", fresh.getExpireTime());
        return res;
    }

    @Override
    public GroupbuyTeam teamDetail(Long teamId) {
        GroupbuyTeam t = teamMapper.selectById(teamId);
        if (t == null) throw new BizException(404, "团不存在");
        return fill(t);
    }

    @Override
    public List<GroupbuyTeam> activeTeams(Long groupbuyId) {
        List<GroupbuyTeam> list = teamMapper.selectList(new LambdaQueryWrapper<GroupbuyTeam>()
                .eq(GroupbuyTeam::getGroupbuyId, groupbuyId).eq(GroupbuyTeam::getStatus, 0)
                .gt(GroupbuyTeam::getExpireTime, LocalDateTime.now()).orderByAsc(GroupbuyTeam::getId));
        list.forEach(this::fill);
        return list;
    }

    @Override
    public List<GroupbuyTeam> myTeams(Long userId) {
        List<GroupbuyMember> ms = memberMapper.selectList(new LambdaQueryWrapper<GroupbuyMember>().eq(GroupbuyMember::getUserId, userId).orderByDesc(GroupbuyMember::getId));
        List<GroupbuyTeam> out = new ArrayList<>();
        for (GroupbuyMember m : ms) {
            GroupbuyTeam t = teamMapper.selectById(m.getTeamId());
            if (t != null) {
                fill(t);
                t.setExtJson(m.getOrderNo()); // 给前端展示“我的订单号”
                out.add(t);
            }
        }
        return out;
    }

    @Override
    public int expireTeams() {
        List<GroupbuyTeam> expired = teamMapper.selectList(new LambdaQueryWrapper<GroupbuyTeam>()
                .eq(GroupbuyTeam::getStatus, 0).lt(GroupbuyTeam::getExpireTime, LocalDateTime.now()).last("LIMIT 50"));
        int n = 0;
        for (GroupbuyTeam t : expired) {
            int rows = teamMapper.update(null, new LambdaUpdateWrapper<GroupbuyTeam>()
                    .eq(GroupbuyTeam::getId, t.getId()).eq(GroupbuyTeam::getStatus, 0).set(GroupbuyTeam::getStatus, 2));
            if (rows > 0) n++;
        }
        return n;
    }

    @Scheduled(fixedDelay = 60000, initialDelay = 30000)
    public void scheduledExpire() {
        try {
            int n = expireTeams();
            if (n > 0) log.info("拼团过期失败 {} 个团", n);
        } catch (Exception e) {
            log.warn("拼团过期任务失败: {}", e.getMessage());
        }
    }

    private GroupbuyTeam fill(GroupbuyTeam t) {
        t.setStatusLabel(t.getStatus() == 1 ? "已成团" : t.getStatus() == 2 ? "已失败" : "拼团中");
        List<GroupbuyMember> ms = memberMapper.selectList(new LambdaQueryWrapper<GroupbuyMember>().eq(GroupbuyMember::getTeamId, t.getId()).orderByAsc(GroupbuyMember::getId));
        t.setMembers(ms);
        return t;
    }

    private static LocalDateTime parse(String s, String label) {
        try {
            return LocalDateTime.parse(s.trim(), DT);
        } catch (Exception e) {
            throw new BizException(400, label + "格式应为 yyyy-MM-dd HH:mm:ss");
        }
    }
}

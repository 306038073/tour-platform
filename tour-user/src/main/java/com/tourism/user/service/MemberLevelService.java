package com.tourism.user.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.tourism.user.entity.UserMember;
import com.tourism.user.mapper.UserMemberMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * 会员等级规则（ADR-009 可扩展：阈值全部可配置，以后加“付费会员/成长值加速”只改这里）。
 *
 * <p>构成：等级只看<b>累计获得积分 total_points</b>（消费/评价/签到涨得多就升级），
 * 与当前余额 points 无关（花掉积分不会掉级）。
 *
 * <p>默认阈值（可用 application.yml 的 tour.member.thresholds 覆盖）：
 * <pre>
 *   普通 1：0       银卡 2：1000    金卡 3：5000    黑金 4：20000
 * </pre>
 * 配置格式：`tour.member.thresholds=0,1000,5000,20000`（依次是 1/2/3/4 级门槛）。
 */
@Service
public class MemberLevelService {

    public static final int MAX_LEVEL = 4;

    private final UserMemberMapper memberMapper;
    private final int[] thresholds;

    public MemberLevelService(UserMemberMapper memberMapper,
                              @Value("${tour.member.thresholds:0,1000,5000,20000}") String thresholdsStr) {
        this.memberMapper = memberMapper;
        this.thresholds = parseThresholds(thresholdsStr);
    }

    private static int[] parseThresholds(String s) {
        String[] parts = s == null ? new String[0] : s.split(",");
        int[] t = {0, 1000, 5000, 20000};
        for (int i = 0; i < Math.min(parts.length, t.length); i++) {
            try {
                t[i] = Integer.parseInt(parts[i].trim());
            } catch (NumberFormatException ignore) {
                // 配置写错就保持默认值，不影响启动
            }
        }
        return t;
    }

    /** 按累计积分算等级（1~4） */
    public int levelOf(Integer totalPoints) {
        int total = totalPoints == null ? 0 : totalPoints;
        for (int i = MAX_LEVEL - 1; i >= 0; i--) {
            if (total >= thresholds[i]) {
                return i + 1;
            }
        }
        return 1;
    }

    /**
     * 按累计积分重新计算并落库成员等级，返回新等级。
     * 只升不降：调低阈值或积分变动后也不会让用户掉级。
     */
    public int refreshLevel(Long userId) {
        UserMember m = memberMapper.selectOne(new LambdaQueryWrapper<UserMember>().eq(UserMember::getUserId, userId));
        if (m == null) {
            return 1;
        }
        int now = m.getLevel() == null ? 1 : m.getLevel();
        int target = Math.max(now, levelOf(m.getTotalPoints()));
        if (target != now) {
            m.setLevel(target);
            memberMapper.updateById(m);
        }
        return target;
    }

    /** 给前端展示：当前等级到下一级的累计积分门槛（已是最高级返回 null） */
    public Integer nextThreshold(int level) {
        if (level >= MAX_LEVEL) {
            return null;
        }
        return thresholds[level];
    }
}

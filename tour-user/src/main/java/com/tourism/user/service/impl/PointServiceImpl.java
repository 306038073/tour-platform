package com.tourism.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.tourism.common.exception.BizException;
import com.tourism.user.dto.PointLogVO;
import com.tourism.user.entity.PointLog;
import com.tourism.user.entity.UserMember;
import com.tourism.user.mapper.PointLogMapper;
import com.tourism.user.mapper.UserMemberMapper;
import com.tourism.user.service.MemberLevelService;
import com.tourism.user.service.PointService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 积分服务实现：余额存在 t_user_member，每次变动写一条 t_point_log。
 * 扣减用“条件更新 points >= value”保证并发安全（不会扣成负数）。
 */
@Service
public class PointServiceImpl implements PointService {

    public static final int ERR_NO_MEMBER = 10008;
    public static final int ERR_POINT_NOT_ENOUGH = 10009;
    public static final int ERR_POINT_VALUE = 10010;

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final UserMemberMapper memberMapper;
    private final PointLogMapper pointLogMapper;
    private final MemberLevelService memberLevelService;

    public PointServiceImpl(UserMemberMapper memberMapper, PointLogMapper pointLogMapper,
                            MemberLevelService memberLevelService) {
        this.memberMapper = memberMapper;
        this.pointLogMapper = pointLogMapper;
        this.memberLevelService = memberLevelService;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int addPoints(Long userId, int value, String reason, String bizNo, String remark) {
        if (value <= 0) {
            throw new BizException(ERR_POINT_VALUE, "增加积分必须大于 0");
        }
        UserMember m = requireMember(userId);
        int after = (m.getPoints() == null ? 0 : m.getPoints()) + value;
        int total = (m.getTotalPoints() == null ? 0 : m.getTotalPoints()) + value;
        memberMapper.update(null, new LambdaUpdateWrapper<UserMember>()
                .eq(UserMember::getUserId, userId)
                .set(UserMember::getPoints, after)
                .set(UserMember::getTotalPoints, total)
                .set(UserMember::getGrowthValue, m.getGrowthValue() == null ? value : m.getGrowthValue() + value));
        writeLog(userId, value, after, reason, bizNo, remark);
        // 累计积分变动后自动重算会员等级（只升不降）
        memberLevelService.refreshLevel(userId);
        return after;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int deductPoints(Long userId, int value, String reason, String bizNo, String remark) {
        if (value <= 0) {
            throw new BizException(ERR_POINT_VALUE, "扣减积分必须大于 0");
        }
        UserMember m = requireMember(userId);
        // 条件更新：只有余额够才扣，避免并发下扣成负数
        int rows = memberMapper.update(null, new LambdaUpdateWrapper<UserMember>()
                .eq(UserMember::getUserId, userId)
                .ge(UserMember::getPoints, value)
                .setSql("points = points - " + value));
        if (rows == 0) {
            throw new BizException(ERR_POINT_NOT_ENOUGH, "积分不足");
        }
        int after = m.getPoints() - value;
        writeLog(userId, -value, after, reason, bizNo, remark);
        return after;
    }

    @Override
    public int balance(Long userId) {
        UserMember m = memberMapper.selectOne(new LambdaQueryWrapper<UserMember>().eq(UserMember::getUserId, userId));
        return m == null || m.getPoints() == null ? 0 : m.getPoints();
    }

    @Override
    public List<PointLogVO> logs(Long userId, int limit) {
        int n = Math.min(Math.max(limit, 1), 200);
        List<PointLog> list = pointLogMapper.selectList(new LambdaQueryWrapper<PointLog>()
                .eq(PointLog::getUserId, userId)
                .orderByDesc(PointLog::getCreateTime)
                .last("LIMIT " + n));
        return list.stream().map(p -> {
            PointLogVO vo = new PointLogVO();
            vo.setId(p.getId());
            vo.setChangeValue(p.getChangeValue());
            vo.setBalanceAfter(p.getBalanceAfter());
            vo.setReason(p.getReason());
            vo.setBizNo(p.getBizNo());
            vo.setRemark(p.getRemark());
            vo.setCreateTime(p.getCreateTime() == null ? null : p.getCreateTime().format(FMT));
            return vo;
        }).toList();
    }

    private UserMember requireMember(Long userId) {
        UserMember m = memberMapper.selectOne(new LambdaQueryWrapper<UserMember>().eq(UserMember::getUserId, userId));
        if (m == null) {
            throw new BizException(ERR_NO_MEMBER, "会员信息不存在");
        }
        return m;
    }

    private void writeLog(Long userId, int change, int after, String reason, String bizNo, String remark) {
        PointLog log = new PointLog();
        log.setUserId(userId);
        log.setChangeValue(change);
        log.setBalanceAfter(after);
        log.setReason(reason);
        log.setBizNo(bizNo);
        log.setRemark(remark);
        log.setDeleted(0);
        pointLogMapper.insert(log);
    }
}

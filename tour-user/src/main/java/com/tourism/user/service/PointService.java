package com.tourism.user.service;

import com.tourism.user.dto.PointLogVO;

import java.util.List;

/** 积分服务接口：加/扣积分、查流水、查余额。 */
public interface PointService {

    /** 增加积分（写流水 + 更新余额），返回变动后余额 */
    int addPoints(Long userId, int value, String reason, String bizNo, String remark);

    /** 扣减积分（余额不足会抛业务异常），返回变动后余额 */
    int deductPoints(Long userId, int value, String reason, String bizNo, String remark);

    /** 当前积分余额 */
    int balance(Long userId);

    /** 积分流水（最近 N 条） */
    List<PointLogVO> logs(Long userId, int limit);
}

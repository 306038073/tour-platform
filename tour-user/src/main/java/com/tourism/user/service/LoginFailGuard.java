package com.tourism.user.service;

/**
 * 登录失败锁定（防撞库/爆破）：同一账号连续失败 N 次锁定一段时间。
 */
public interface LoginFailGuard {

    /** 记录一次失败；返回 true 表示已触发锁定 */
    boolean recordFailure(String account);

    /** 当前是否处于锁定中 */
    boolean isLocked(String account);

    /** 登录成功，清空失败计数 */
    void clear(String account);

    /** 还要等多少秒才能再试（未锁定返回 0） */
    long lockRemainingSeconds(String account);
}

package com.tourism.user.wechat;

/**
 * “code 换 openid”的抽象（ADR-006 外部依赖接口化）：真实现走微信 jscode2session，模拟实现本地生成。
 * 以后要换成真微信登录，只换实现类，不动业务流程。
 */
public interface WxCodeToOpenid {

    /**
     * 用小程序 wx.login() 拿到的 code 换取 openid。
     * @throws com.tourism.common.exception.BizException 微信返回错误时
     */
    String code2openid(String code);
}

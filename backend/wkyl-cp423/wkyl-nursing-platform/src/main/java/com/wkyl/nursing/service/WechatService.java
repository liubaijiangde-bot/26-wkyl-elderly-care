package com.wkyl.nursing.service;

/**
 * 微信接口调用Service
 *
 * @author itheima
 */
public interface WechatService {

    /**
     * 获取openid
     *
     * @param code 临时登录凭证
     * @return openid
     */
    String getOpenid(String code);

    /**
     * 获取手机号
     *
     * @param detailCode 手机号临时凭证
     * @return 手机号
     */
    String getPhone(String detailCode);
}

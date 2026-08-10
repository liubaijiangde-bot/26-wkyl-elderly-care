package com.wkyl.nursing.service.impl;

import com.wkyl.nursing.service.WechatService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

/**
 * 开发环境 Mock 微信服务 —— 不实际调用微信 API，返回固定值
 * 激活方式：在 application.yml 中设置 spring.profiles.active: dev
 */
@Slf4j
@Service
@Profile("dev")
public class MockWechatServiceImpl implements WechatService {

    private static final String MOCK_OPENID = "mock-openid-12345";
    private static final String MOCK_PHONE = "13800138000";

    @Override
    public String getOpenid(String code) {
        log.info("【Mock】获取 openId，code={}，返回固定值：{}", code, MOCK_OPENID);
        return MOCK_OPENID;
    }

    @Override
    public String getPhone(String detailCode) {
        log.info("【Mock】获取手机号，phoneCode={}，返回固定值：{}", detailCode, MOCK_PHONE);
        return MOCK_PHONE;
    }
}

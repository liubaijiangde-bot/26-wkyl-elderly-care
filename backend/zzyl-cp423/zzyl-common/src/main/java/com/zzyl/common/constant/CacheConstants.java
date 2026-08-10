package com.zzyl.common.constant;

/**
 * 缓存的key 常量
 * 
 * @author ruoyi
 */
public class CacheConstants
{
    /**
     * 登录用户 redis key
     */
    public static final String LOGIN_TOKEN_KEY = "login_tokens:";

    /**
     * 验证码 redis key
     */
    public static final String CAPTCHA_CODE_KEY = "captcha_codes:";

    /**
     * 参数管理 cache key
     */
    public static final String SYS_CONFIG_KEY = "sys_config:";

    /**
     * 字典管理 cache key
     */
    public static final String SYS_DICT_KEY = "sys_dict:";

    /**
     * 防重提交 redis key
     */
    public static final String REPEAT_SUBMIT_KEY = "repeat_submit:";

    /**
     * 限流 redis key
     */
    public static final String RATE_LIMIT_KEY = "rate_limit:";

    /**
     * 登录账户密码错误次数 redis key
     */
    public static final String PWD_ERR_CNT_KEY = "pwd_err_cnt:";

    /**
     * IoT平台所有产品列表 redis key
     */
    public static final String IOT_ALL_PRODUCT_LIST = "iot:all_product";

    /**
     * 设备最后一次上报数据 redis key (Hash)
     */
    public static final String IOT_DEVICE_LAST_DATA = "iot:device_last_data";

    /**
     * 报警规则触发累计计数 前缀
     */
    public static final String ALERT_TRIGGER_COUNT_PREFIX = "iot:alert_trigger_count:";

    /**
     * 报警规则沉默期 前缀
     */
    public static final String ALERT_SILENT_PREFIX = "iot:alert_silent:";

    /**
     * AI助手：Dify 会话ID（sessionId -> conversationId）
     */
    public static final String AI_ASSISTANT_DIFY_CONV = "ai:assistant:dify_conv:";

    /**
     * AI助手：Function Calling 会话消息历史（sessionId -> List<JSON>）
     */
    public static final String AI_ASSISTANT_MESSAGE_HISTORY = "ai:assistant:messages:";

    /**
     * AI健康分析：健康周报缓存（iotId:weekStart -> JSON）
     */
    public static final String AI_HEALTH_WEEKLY_REPORT = "ai:health:weekly_report:";
}

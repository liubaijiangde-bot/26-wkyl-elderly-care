package com.zzyl.framework.config;

import java.util.Date;
import org.apache.ibatis.reflection.MetaObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import com.zzyl.common.utils.SecurityUtils;

/**
 * MyBatis-Plus 自动填充处理器
 *
 * @author ruoyi
 */
public class MybatisPlusMetaObjectHandler implements MetaObjectHandler
{
    private static final Logger log = LoggerFactory.getLogger(MybatisPlusMetaObjectHandler.class);

    @Override
    public void insertFill(MetaObject metaObject)
    {
        String username = getLoginUsername();
        Date now = new Date();
        this.setFieldValByName("createTime", now, metaObject);
        this.setFieldValByName("createBy", username, metaObject);
        this.setFieldValByName("updateTime", now, metaObject);
        this.setFieldValByName("updateBy", username, metaObject);
        log.debug("insertFill: createBy={}, createTime={}", username, now);
    }

    @Override
    public void updateFill(MetaObject metaObject)
    {
        String username = getLoginUsername();
        Date now = new Date();
        this.setFieldValByName("updateTime", now, metaObject);
        this.setFieldValByName("updateBy", username, metaObject);
        log.debug("updateFill: updateBy={}, updateTime={}", username, now);
    }

    private String getLoginUsername()
    {
        try
        {
            return SecurityUtils.getUsername();
        }
        catch (Exception e)
        {
            return "";
        }
    }
}

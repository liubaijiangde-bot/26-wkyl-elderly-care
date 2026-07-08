package com.zzyl.generator.util;

import java.util.Properties;
import org.apache.velocity.app.Velocity;
import org.apache.velocity.runtime.resource.loader.FileResourceLoader;
import com.zzyl.common.constant.Constants;

/**
 * VelocityEngine工厂
 *
 * @author ruoyi
 */
public class VelocityInitializer
{
    private static boolean initialized = false;

    /**
     * 初始化vm方法
     */
    public static void initVelocity()
    {
        if (initialized)
        {
            return;
        }
        Properties p = new Properties();
        try
        {
            // 使用文件资源加载器，从模块的resources目录加载模板
            p.setProperty("resource.loader.file.class", FileResourceLoader.class.getName());
            p.setProperty("file.resource.loader.path", getTemplateBasePath());
            // 定义字符集
            p.setProperty(Velocity.INPUT_ENCODING, Constants.UTF8);
            // 初始化Velocity引擎，指定配置Properties
            Velocity.init(p);
            initialized = true;
        }
        catch (Exception e)
        {
            throw new RuntimeException(e);
        }
    }

    /**
     * 获取模板文件根路径
     */
    private static String getTemplateBasePath()
    {
        // 优先从项目源码路径加载（开发环境）
        String userDir = System.getProperty("user.dir");
        java.io.File devPath = new java.io.File(userDir, "../zzyl-generator/src/main/resources");
        if (devPath.exists())
        {
            return devPath.getAbsolutePath();
        }
        // 回退：从target/classes加载
        java.io.File targetPath = new java.io.File(userDir, "../zzyl-generator/target/classes");
        if (targetPath.exists())
        {
            return targetPath.getAbsolutePath();
        }
        throw new RuntimeException("无法找到模板文件路径，请检查 zzyl-generator 模块路径");
    }
}

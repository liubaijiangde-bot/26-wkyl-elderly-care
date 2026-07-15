package com.zzyl.nursing.job;

import com.zzyl.nursing.service.IAlertRuleService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * 报警数据过滤定时任务
 * 每分钟执行一次，检查设备上报数据是否触发报警规则
 *
 * @author alexis
 * @date 2026-07-15
 */
@Component("alertJob")
@Slf4j
public class AlertJob {

    @Autowired
    private IAlertRuleService alertRuleService;

    /**
     * 设备数据报警过滤
     * Cron: 0 * * * * ?（每分钟执行一次）
     */
    public void deviceDataAlertFilter() {
        log.info("报警数据过滤定时任务开始执行...");
        try {
            alertRuleService.alertFilter();
        } catch (Exception e) {
            log.error("报警数据过滤定时任务执行异常", e);
        }
    }
}

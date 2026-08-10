package com.wkyl.nursing.service;

import java.util.List;
import com.wkyl.common.core.page.TableDataInfo;
import com.wkyl.nursing.domain.AlertRule;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * 报警规则Service接口
 * 
 * @author alexis
 * @date 2026-07-15
 */
public interface IAlertRuleService extends IService<AlertRule>
{
    /**
     * 查询报警规则
     * 
     * @param id 报警规则主键
     * @return 报警规则
     */
    public AlertRule selectAlertRuleById(Long id);

    /**
     * 查询报警规则列表
     * 
     * @param alertRule 报警规则
     * @return 报警规则集合
     */
    public List<AlertRule> selectAlertRuleList(AlertRule alertRule);

    /**
     * 新增报警规则
     * 
     * @param alertRule 报警规则
     * @return 结果
     */
    public int insertAlertRule(AlertRule alertRule);

    /**
     * 修改报警规则
     * 
     * @param alertRule 报警规则
     * @return 结果
     */
    public int updateAlertRule(AlertRule alertRule);

    /**
     * 批量删除报警规则
     * 
     * @param ids 需要删除的报警规则主键集合
     * @return 结果
     */
    public int deleteAlertRuleByIds(Long[] ids);

    /**
     * 删除报警规则信息
     *
     * @param id 报警规则主键
     * @return 结果
     */
    public int deleteAlertRuleById(Long id);

    /**
     * 分页查询报警规则（含规则名称、功能名称、产品ID筛选）
     *
     * @param alertRule 筛选条件
     * @param pageNum   页码
     * @param pageSize  每页大小
     * @return 分页结果
     */
    TableDataInfo selectAlertRulePage(AlertRule alertRule, Integer pageNum, Integer pageSize);

    /**
     * 设备数据报警过滤
     * 定时任务调用，检查Redis中的最新设备数据是否触发报警规则
     */
    void alertFilter();
}

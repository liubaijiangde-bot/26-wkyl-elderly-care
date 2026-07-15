package com.zzyl.nursing.service.impl;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.zzyl.common.constant.CacheConstants;
import com.zzyl.common.constant.HttpStatus;
import com.zzyl.common.core.page.TableDataInfo;
import com.zzyl.common.utils.StringUtils;
import com.zzyl.nursing.domain.AlertData;
import com.zzyl.nursing.domain.DeviceData;
import com.zzyl.nursing.mapper.DeviceMapper;
import com.zzyl.nursing.service.IAlertDataService;
import com.zzyl.system.mapper.SysUserRoleMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import com.zzyl.nursing.mapper.AlertRuleMapper;
import com.zzyl.nursing.domain.AlertRule;
import com.zzyl.nursing.service.IAlertRuleService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;

/**
 * 报警规则Service业务层处理
 * 
 * @author alexis
 * @date 2026-07-15
 */
@Slf4j
@Service
public class AlertRuleServiceImpl extends ServiceImpl<AlertRuleMapper, AlertRule> implements IAlertRuleService
{
    @Autowired
    private AlertRuleMapper alertRuleMapper;

    @Autowired
    private RedisTemplate<String, String> redisTemplate;

    @Autowired
    private SysUserRoleMapper userRoleMapper;

    @Autowired
    private DeviceMapper deviceMapper;

    @Autowired
    private IAlertDataService alertDataService;

    @Value("${alert.deviceMaintainerRole}")
    private String deviceMaintainerRole;

    @Value("${alert.managerRole}")
    private String managerRole;

    /**
     * 查询报警规则
     * 
     * @param id 报警规则主键
     * @return 报警规则
     */
    @Override
    public AlertRule selectAlertRuleById(Long id)
    {
        return alertRuleMapper.selectById(id);
    }

    /**
     * 查询报警规则列表
     * 
     * @param alertRule 报警规则
     * @return 报警规则
     */
    @Override
    public List<AlertRule> selectAlertRuleList(AlertRule alertRule)
    {
        return alertRuleMapper.selectAlertRuleList(alertRule);
    }

    /**
     * 新增报警规则
     * 
     * @param alertRule 报警规则
     * @return 结果
     */
    @Override
    public int insertAlertRule(AlertRule alertRule)
    {
        return alertRuleMapper.insert(alertRule);
    }

    /**
     * 修改报警规则
     * 
     * @param alertRule 报警规则
     * @return 结果
     */
    @Override
    public int updateAlertRule(AlertRule alertRule)
    {
        return alertRuleMapper.updateById(alertRule);
    }

    /**
     * 批量删除报警规则
     * 
     * @param ids 需要删除的报警规则主键
     * @return 结果
     */
    @Override
    public int deleteAlertRuleByIds(Long[] ids)
    {
        return alertRuleMapper.deleteBatchIds(Arrays.asList(ids));
    }

    /**
     * 删除报警规则信息
     *
     * @param id 报警规则主键
     * @return 结果
     */
    @Override
    public int deleteAlertRuleById(Long id)
    {
        return alertRuleMapper.deleteById(id);
    }

    /**
     * 分页查询报警规则（含规则名称、功能名称、产品ID筛选）
     */
    @Override
    public TableDataInfo selectAlertRulePage(AlertRule alertRule, Integer pageNum, Integer pageSize) {
        LambdaQueryWrapper<AlertRule> wrapper = new LambdaQueryWrapper<>();

        // 精确匹配条件
        if (StringUtils.isNotEmpty(alertRule.getAlertRuleName())) {
            wrapper.eq(AlertRule::getAlertRuleName, alertRule.getAlertRuleName());
        }
        if (StringUtils.isNotEmpty(alertRule.getFunctionName())) {
            wrapper.eq(AlertRule::getFunctionName, alertRule.getFunctionName());
        }
        if (StringUtils.isNotEmpty(alertRule.getProductKey())) {
            wrapper.eq(AlertRule::getProductKey, alertRule.getProductKey());
        }
        if (alertRule.getAlertDataType() != null) {
            wrapper.eq(AlertRule::getAlertDataType, alertRule.getAlertDataType());
        }
        if (alertRule.getStatus() != null) {
            wrapper.eq(AlertRule::getStatus, alertRule.getStatus());
        }

        wrapper.orderByDesc(AlertRule::getCreateTime);

        Page<AlertRule> page = new Page<>(pageNum, pageSize);
        page = page(page, wrapper);

        // 计算 rules 字段（在查询后填充，因为它不是数据库字段）
        for (AlertRule record : page.getRecords()) {
            if (record.getRules() == null || record.getRules().isEmpty()) {
                // getRules() 会自动计算
            }
        }

        TableDataInfo tableData = new TableDataInfo();
        tableData.setCode(HttpStatus.SUCCESS);
        tableData.setMsg("操作成功");
        tableData.setRows(page.getRecords());
        tableData.setTotal(page.getTotal());
        return tableData;
    }

    /**
     * 设备数据报警过滤
     * 定时任务调用，检查Redis中的最新设备数据是否触发报警规则
     */
    @Override
    public void alertFilter() {
        //查询所有启用的规则
        long count = count(Wrappers.<AlertRule>lambdaQuery().eq(AlertRule::getStatus, 1));
        if (count <= 0) {
            return;
        }
        //从Redis中读取所有设备最新上报数据
        List<Object> values = redisTemplate.opsForHash().values(CacheConstants.IOT_DEVICE_LAST_DATA);
        if (CollUtil.isEmpty(values)) {
            return;
        }
        //转换为DeviceData列表（每个Hash值是一个DeviceData JSON对象，不是数组）
        List<DeviceData> deviceDatas = new ArrayList<>();
        for (Object v : values) {
            try {
                DeviceData dd = JSONUtil.toBean(v.toString(), DeviceData.class);
                if (dd != null) {
                    deviceDatas.add(dd);
                }
            } catch (Exception e) {
                log.warn("解析设备数据JSON失败: {}", v, e);
            }
        }

        //逐条匹配报警规则
        deviceDatas.forEach(d -> alertFilter(d));
    }

    /**
     * 对单条设备数据执行报警规则过滤
     *
     * @param deviceData 设备数据
     */
    private void alertFilter(DeviceData deviceData) {
        //判断当前上报数据是否超过1分钟
        LocalDateTime alarmTime = deviceData.getAlarmTime();
        long between = LocalDateTimeUtil.between(alarmTime, LocalDateTime.now(), ChronoUnit.SECONDS);
        if (between > 60) {
            return;
        }
        //查询该产品+功能的所有全局规则（iotId = -1）
        List<AlertRule> allRules = list(Wrappers.<AlertRule>lambdaQuery()
                .eq(AlertRule::getProductKey, deviceData.getProductKey())
                .eq(AlertRule::getFunctionId, deviceData.getFunctionId())
                .eq(AlertRule::getIotId, "-1")
                .eq(AlertRule::getStatus, 1));

        //查询该设备专属的规则
        List<AlertRule> iotIdRules = list(Wrappers.<AlertRule>lambdaQuery()
                .eq(AlertRule::getProductKey, deviceData.getProductKey())
                .eq(AlertRule::getFunctionId, deviceData.getFunctionId())
                .eq(AlertRule::getIotId, deviceData.getIotId())
                .eq(AlertRule::getStatus, 1));
        //合并
        Collection<AlertRule> allArertRules = CollUtil.addAll(allRules, iotIdRules);
        //如果为空，不处理
        if (CollUtil.isEmpty(allArertRules)) {
            return;
        }
        //遍历规则，匹配报警
        allArertRules.forEach(alertRule -> deviceDataAlarmHandler(alertRule, deviceData));
    }

    /**
     * 判断设备数据是否触发报警规则
     *
     * @param rule       报警规则
     * @param deviceData 设备数据
     */
    private void deviceDataAlarmHandler(AlertRule rule, DeviceData deviceData) {
        //判断上报时间是否在规则生效时段内 00:00:00~23:59:59
        String[] split = rule.getAlertEffectivePeriod().split("~");
        LocalTime startTime = LocalTime.parse(split[0]);
        LocalTime endTime = LocalTime.parse(split[1]);
        //获取上报时间
        LocalTime time = LocalDateTimeUtil.of(deviceData.getAlarmTime()).toLocalTime();
        //如果上报时间不在生效时段内，不处理
        if (time.isBefore(startTime) || time.isAfter(endTime)) {
            return;
        }
        //获取IOTID
        String iotId = deviceData.getIotId();
        //触发统计key
        String aggCountKey = CacheConstants.ALERT_TRIGGER_COUNT_PREFIX + iotId + ":" + deviceData.getFunctionId() + ":" + rule.getId();

        //数据对比：上报数据值和规则中的阈值进行对比
        //compare x==y 返回0  x>y 返回大于0  x<y 返回小于0的值
        double dataValue;
        try {
            dataValue = Double.parseDouble(deviceData.getDataValue());
        } catch (NumberFormatException e) {
            //非数值类型的数据不参与报警判断
            redisTemplate.delete(aggCountKey);
            return;
        }
        int compare = NumberUtil.compare(dataValue, rule.getValue());
        if ((rule.getOperator().equals(">=") && compare >= 0) || (rule.getOperator().equals("<") && compare < 0)) {
            log.info("当前上报数据符合规则异常，iotId={}，functionId={}，value={}，operator={}，threshold={}",
                    iotId, deviceData.getFunctionId(), dataValue, rule.getOperator(), rule.getValue());
        } else {
            //不符合规则，清除触发计数
            redisTemplate.delete(aggCountKey);
            return;
        }
        //异常数据累加计数
        //判断是否在沉默期内
        String silentKey = CacheConstants.ALERT_SILENT_PREFIX + iotId + ":" + deviceData.getFunctionId() + ":" + rule.getId();
        String silentData = redisTemplate.opsForValue().get(silentKey);
        if (StringUtils.isNotEmpty(silentData)) {
            return;
        }
        //触发周期的逻辑
        String aggData = redisTemplate.opsForValue().get(aggCountKey);
        int count = StringUtils.isEmpty(aggData) ? 1 : Integer.parseInt(aggData) + 1;
        //如果count和规则中持续周期的值相等，则触发报警
        if (ObjectUtil.notEqual(count, rule.getDuration())) {
            //累加计数
            redisTemplate.opsForValue().set(aggCountKey, count + "");
            return;
        }

        //处理报警数据，需要找到对应的人
        List<Long> userIds = new ArrayList<>();
        Integer alertDataType = rule.getAlertDataType();
        if (alertDataType != null && alertDataType.equals(0)) {
            //老人异常数据
            log.info("报警规则为老人异常数据，查找护理员，iotId={}，locationType={}，physicalLocationType={}",
                    iotId, deviceData.getLocationType(), deviceData.getPhysicalLocationType());
            if (deviceData.getLocationType() != null && deviceData.getLocationType().equals(0)) {
                //随身设备：直接通过设备绑定位置找到老人ID → 护理员ID
                userIds = deviceMapper.selectNursingIdsByIotIdWithElder(iotId);
                log.info("随身设备查询护理员结果，iotId={}，userIds={}", iotId, userIds);
            } else if (deviceData.getLocationType() != null && deviceData.getLocationType().equals(1)
                    && deviceData.getPhysicalLocationType() != null && deviceData.getPhysicalLocationType().equals(2)) {
                //床位设备：通过床位ID → 老人ID → 护理员ID
                userIds = deviceMapper.selectNursingIdsByIotIdWithBed(iotId);
                log.info("床位设备查询护理员结果，iotId={}，userIds={}", iotId, userIds);
            } else {
                log.warn("设备位置类型不匹配，无法查找护理员，iotId={}，locationType={}，physicalLocationType={}",
                        iotId, deviceData.getLocationType(), deviceData.getPhysicalLocationType());
            }
        } else {
            //设备异常数据：通知维修工
            userIds = userRoleMapper.selectUserIdByRoleName(deviceMaintainerRole);
            log.info("设备异常数据查询维修工结果，roleName={}，userIds={}", deviceMaintainerRole, userIds);
        }
        //报警数据还需要通知管理人员
        List<Long> managerIds = userRoleMapper.selectUserIdByRoleName(managerRole);
        log.info("查询管理人员结果，roleName={}，userIds={}", managerRole, managerIds);
        Collection<Long> allUserIds = CollUtil.addAll(userIds, managerIds);
        //去重
        allUserIds = CollUtil.distinct(allUserIds);

        //如果没有找到任何通知人，仍然保存一条报警记录（userId置空），确保报警数据可见
        if (CollUtil.isEmpty(allUserIds)) {
            log.warn("未找到任何通知人，保存无关联用户的报警记录，ruleId={}，iotId={}，alertDataType={}",
                    rule.getId(), iotId, alertDataType);
            insertAlertData(java.util.Collections.emptyList(), rule, deviceData);
        } else {
            log.info("准备保存报警数据，ruleId={}，通知人数={}，userIds={}", rule.getId(), allUserIds.size(), allUserIds);
            insertAlertData(allUserIds, rule, deviceData);
        }

        //报警数据保存成功后，删除触发计数并设置沉默期
        redisTemplate.delete(aggCountKey);
        redisTemplate.opsForValue().set(silentKey, "1", rule.getAlertSilentPeriod(), TimeUnit.MINUTES);
    }

    /**
     * 保存报警数据
     *
     * @param allUserIds 需要通知的用户ID集合
     * @param rule       报警规则
     * @param deviceData 设备数据
     */
    private void insertAlertData(Collection<Long> allUserIds, AlertRule rule, DeviceData deviceData) {
        //对象拷贝
        AlertData alertData = BeanUtil.toBean(deviceData, AlertData.class);
        alertData.setAlertRuleId(rule.getId());
        //报警原因：功能名+运算符+阈值,持续N个周期就报警
        String alertReason = CharSequenceUtil.format("{}{}{},持续{}个周期就报警",
                rule.getFunctionName(), rule.getOperator(), rule.getValue(), rule.getDuration());
        alertData.setAlertReason(alertReason);
        alertData.setStatus("0");
        alertData.setType(String.valueOf(rule.getAlertDataType()));

        List<AlertData> list;
        if (CollUtil.isEmpty(allUserIds)) {
            //没有通知人时，保存一条无关联用户的报警记录
            alertData.setUserId("");
            list = java.util.Collections.singletonList(alertData);
        } else {
            //为每个通知人各生成一条报警记录
            list = allUserIds.stream().map(userId -> {
                AlertData dbAlertData = BeanUtil.toBean(alertData, AlertData.class);
                dbAlertData.setUserId(String.valueOf(userId));
                dbAlertData.setId(null);
                return dbAlertData;
            }).collect(Collectors.toList());
        }

        //批量保存
        alertDataService.saveBatch(list);
        log.info("报警数据已生成，规则ID={}，通知人数={}", rule.getId(), list.size());
    }
}

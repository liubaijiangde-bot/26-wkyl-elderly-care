package com.zzyl.nursing.service.impl;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.zzyl.nursing.domain.CheckIn;
import com.zzyl.nursing.domain.CheckInConfig;
import com.zzyl.nursing.domain.Elder;
import com.zzyl.nursing.domain.NursingElder;
import com.zzyl.nursing.domain.NursingLevel;
import com.zzyl.nursing.domain.NursingProject;
import com.zzyl.nursing.domain.NursingTask;
import com.zzyl.nursing.mapper.NursingTaskMapper;
import com.zzyl.nursing.service.ICheckInConfigService;
import com.zzyl.nursing.service.ICheckInService;
import com.zzyl.nursing.service.INursingElderService;
import com.zzyl.nursing.service.INursingLevelService;
import com.zzyl.nursing.service.INursingPlanService;
import com.zzyl.nursing.service.INursingProjectService;
import com.zzyl.nursing.service.INursingTaskService;
import com.zzyl.nursing.vo.NursingPlanVo;
import com.zzyl.nursing.vo.NursingProjectPlanVo;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.zzyl.common.core.domain.entity.SysUser;
import com.zzyl.nursing.dto.NursingTaskOperationDto;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

/**
 * 护理任务Service业务层处理
 *
 * @author alexis
 * @date 2024-11-17
 */
@Service
public class NursingTaskServiceImpl extends ServiceImpl<NursingTaskMapper, NursingTask> implements INursingTaskService
{
    @Autowired
    private NursingTaskMapper nursingTaskMapper;

    @Autowired
    private ICheckInService checkInService;
    @Autowired
    private ICheckInConfigService checkInConfigService;
    @Autowired
    private INursingLevelService nursingLevelService;
    @Autowired
    private INursingPlanService nursingPlanService;
    @Autowired
    private INursingElderService nursingElderService;
    @Autowired
    private INursingProjectService nursingProjectService;

    /**
     * 查询护理任务
     */
    @Override
    public NursingTask selectNursingTaskById(Long id)
    {
        return getById(id);
    }

    /**
     * 查询护理任务列表
     */
    @Override
    public List<NursingTask> selectNursingTaskList(NursingTask nursingTask)
    {
        return nursingTaskMapper.selectNursingTaskList(nursingTask);
    }

    /**
     * 新增护理任务
     */
    @Override
    public int insertNursingTask(NursingTask nursingTask)
    {
        return save(nursingTask) ? 1 : 0;
    }

    /**
     * 修改护理任务
     */
    @Override
    public int updateNursingTask(NursingTask nursingTask)
    {
        return updateById(nursingTask) ? 1 : 0;
    }

    /**
     * 批量删除护理任务
     */
    @Override
    public int deleteNursingTaskByIds(Long[] ids)
    {
        return removeByIds(Arrays.asList(ids)) ? 1 : 0;
    }

    /**
     * 删除护理任务信息
     */
    @Override
    public int deleteNursingTaskById(Long id)
    {
        return removeById(id) ? 1 : 0;
    }

    /**
     * 为指定老人生成护理任务（每个护理项目生成 1 条，预计服务时间=创建时间+4小时）
     */
    @Override
    public void createMonthTask(Elder elder) {
        if (elder == null) {
            return;
        }

        // 查入住信息
        CheckIn checkIn = checkInService.getOne(
                Wrappers.<CheckIn>lambdaQuery().eq(CheckIn::getElderId, elder.getId()));
        if (checkIn == null) {
            return;
        }

        // 查入住配置（护理等级ID）
        CheckInConfig config = checkInConfigService.getOne(
                Wrappers.<CheckInConfig>lambdaQuery().eq(CheckInConfig::getCheckInId, checkIn.getId()));
        if (config == null) {
            return;
        }

        // 查护理等级 → 护理计划ID
        NursingLevel level = nursingLevelService.selectNursingLevelById(config.getNursingLevelId());
        if (level == null) {
            return;
        }

        // 查护理计划（含项目计划列表）
        NursingPlanVo plan = nursingPlanService.selectNursingPlanById(level.getLplanId());
        if (plan == null || plan.getProjectPlans() == null || plan.getProjectPlans().isEmpty()) {
            return;
        }

        // 查护理员，多个逗号拼接
        List<NursingElder> nursingElders = nursingElderService.list(
                Wrappers.<NursingElder>lambdaQuery().eq(NursingElder::getElderId, elder.getId()));
        String nursingIds = nursingElders.stream()
                .map(ne -> String.valueOf(ne.getNursingId()))
                .collect(Collectors.joining(","));

        // 查所有护理项目 → Map<项目ID字符串, 项目名称>
        Map<String, String> projectMap = nursingProjectService.list().stream()
                .collect(Collectors.toMap(p -> String.valueOf(p.getId()), NursingProject::getName, (a, b) -> a));

        // 幂等：删除该老人所有"护理计划内"任务，避免重跑产生重复
        this.remove(Wrappers.<NursingTask>lambdaQuery()
                .eq(NursingTask::getElderId, elder.getId())
                .eq(NursingTask::getTaskType, 2));

        // 每个护理项目生成 1 条任务
        List<NursingTask> tasks = new ArrayList<>();
        for (NursingProjectPlanVo v : plan.getProjectPlans()) {
            tasks.add(getNursingTask(elder, v, nursingIds, checkIn, projectMap));        }

        if (tasks.isEmpty()) {
            return;
        }
        saveBatch(tasks);
    }

    /**
     * 取消护理任务
     */
    @Override
    public int cancelNursingTask(NursingTaskOperationDto dto) {
        NursingTask task = getById(dto.getTaskId());
        if (task == null) {
            return 0;
        }
        task.setStatus(3); // 已关闭
        task.setCancelReason(dto.getReason());
        return updateById(task) ? 1 : 0;
    }

    /**
     * 执行护理任务
     */
    @Override
    public int executeNursingTask(NursingTaskOperationDto dto) {
        NursingTask task = getById(dto.getTaskId());
        if (task == null) {
            return 0;
        }
        task.setStatus(2); // 已执行
        task.setMark(dto.getMark());
        task.setTaskImage(dto.getTaskImage());
        task.setRealServerTime(LocalDateTime.now());
        if (dto.getEstimatedServerTime() != null && !dto.getEstimatedServerTime().isEmpty()) {
            task.setEstimatedServerTime(LocalDateTime.parse(dto.getEstimatedServerTime(),
                    DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        }
        return updateById(task) ? 1 : 0;
    }

    /**
     * 护理任务改期
     */
    @Override
    public int rescheduleNursingTask(NursingTaskOperationDto dto) {
        NursingTask task = getById(dto.getTaskId());
        if (task == null) {
            return 0;
        }
        if (dto.getEstimatedServerTime() != null && !dto.getEstimatedServerTime().isEmpty()) {
            task.setEstimatedServerTime(LocalDateTime.parse(dto.getEstimatedServerTime(),
                    DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        }
        return updateById(task) ? 1 : 0;
    }

    /**
     * 根据 nursing_id（可能多个、逗号拼接）查询 sys_user 的 nick_name 并逗号拼接返回
     */
    private String buildNursingNames(String nursingIds) {
        if (nursingIds == null || nursingIds.trim().isEmpty()) {
            return null;
        }
        List<Long> idList = Arrays.stream(nursingIds.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .map(Long::valueOf)
                .collect(Collectors.toList());
        if (idList.isEmpty()) {
            return null;
        }
        List<SysUser> users = nursingTaskMapper.selectNursingUsers(idList);
        Map<Long, String> nameMap = users.stream()
                .collect(Collectors.toMap(SysUser::getUserId, SysUser::getNickName, (a, b) -> a));
        return idList.stream()
                .map(nameMap::get)
                .filter(Objects::nonNull)
                .collect(Collectors.joining(","));
    }


    /** 组装单条护理任务（预计服务时间 = 创建时间后 4 小时） */
    private NursingTask getNursingTask(Elder elder, NursingProjectPlanVo v, String nursingIds,
                                       CheckIn checkIn, Map<String, String> projectMap) {
        NursingTask nursingTask = new NursingTask();
        nursingTask.setStatus(1);                             // 待执行
        nursingTask.setTaskType(2);                          // 护理计划内（NOT NULL 必填）
        nursingTask.setNursingId(nursingIds);
        nursingTask.setNursingName(buildNursingNames(nursingIds)); // 新增：写入护理员姓名
        nursingTask.setElderName(elder.getName());
        nursingTask.setBedNumber(checkIn.getBedNumber());
        nursingTask.setEstimatedServerTime(LocalDateTime.now().plusHours(4)); // 创建时间后4小时
        nursingTask.setProjectId(Integer.parseInt(v.getProjectId()));
        nursingTask.setElderId(elder.getId());
        nursingTask.setProjectName(projectMap.get(v.getProjectId()));
        return nursingTask;
    }
}

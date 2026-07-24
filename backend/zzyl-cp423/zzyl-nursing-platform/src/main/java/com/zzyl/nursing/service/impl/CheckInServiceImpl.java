package com.zzyl.nursing.service.impl;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import com.alibaba.fastjson2.JSON;
import com.zzyl.nursing.domain.Elder;
import com.zzyl.nursing.domain.Contract;
import com.zzyl.nursing.dto.CheckInApplyDto;
import com.zzyl.nursing.dto.CheckInConfigDto;
import com.zzyl.nursing.dto.CheckInContractDto;
import com.zzyl.nursing.dto.CheckInElderDto;
import com.zzyl.nursing.mapper.CheckInConfigMapper;
import com.zzyl.nursing.mapper.ContractMapper;
import com.zzyl.nursing.mapper.ElderMapper;
import com.zzyl.nursing.vo.CheckInConfigVo;
import com.zzyl.nursing.vo.CheckInDetailVo;
import com.zzyl.nursing.vo.CheckInElderVo;
import com.zzyl.nursing.vo.ElderFamilyVo;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.zzyl.nursing.mapper.CheckInMapper;
import com.zzyl.nursing.domain.CheckIn;
import com.zzyl.nursing.service.ICheckInService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.zzyl.nursing.domain.CheckInConfig;

/**
 * 入住Service业务层处理
 *
 * @author alexis
 * @date 2026-07-09
 */
@Service
public class CheckInServiceImpl extends ServiceImpl<CheckInMapper, CheckIn> implements ICheckInService
{
    @Autowired
    private CheckInMapper checkInMapper;

    @Autowired
    private ElderMapper elderMapper;

    @Autowired
    private CheckInConfigMapper checkInConfigMapper;

    @Autowired
    private ContractMapper contractMapper;

    /**
     * 查询入住
     *
     * @param id 入住主键
     * @return 入住
     */
    @Override
    public CheckIn selectCheckInById(Long id)
    {
        return checkInMapper.selectById(id);
    }

    /**
     * 查询入住详情（含老人信息、家属、配置、合同）
     */
    @Override
    public CheckInDetailVo selectCheckInDetailById(Long id) {
        CheckInDetailVo vo = new CheckInDetailVo();

        // 1. 查询入住记录
        CheckIn checkIn = checkInMapper.selectById(id);
        if (checkIn == null) {
            return vo;
        }

        // 2. 封装 checkInConfigVo —— 从入住表获取开始时间、结束时间、床位，从入住配置表获取其他字段
        CheckInConfigVo configVo = new CheckInConfigVo();
        configVo.setStartDate(checkIn.getStartDate());
        configVo.setEndDate(checkIn.getEndDate());
        configVo.setBedNumber(checkIn.getBedNumber());
        // 查询入住配置表补充其他字段
        CheckInConfig config = checkInConfigMapper.selectOne(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<CheckInConfig>()
                        .eq(CheckInConfig::getCheckInId, id));
        if (config != null) {
            BeanUtils.copyProperties(config, configVo);
        }
        vo.setCheckInConfigVo(configVo);

        // 3. 封装 checkInElderVo —— 通过老人ID查询老人表，BeanUtils复制
        Elder elder = elderMapper.selectById(checkIn.getElderId());
        if (elder != null) {
            CheckInElderVo elderVo = new CheckInElderVo();
            BeanUtils.copyProperties(elder, elderVo);
            // 计算年龄
            if (elder.getBirthday() != null) {
                try {
                    LocalDateTime birthDate = LocalDateTime.parse(elder.getBirthday() + "T00:00:00");
                    int age = (int) ChronoUnit.YEARS.between(birthDate, LocalDateTime.now());
                    elderVo.setAge(age);
                } catch (Exception e) {
                    elderVo.setAge(0);
                }
            }
            vo.setCheckInElderVo(elderVo);
        }

        // 4. 封装 elderFamilyVoList —— 从入住表的remark字段读取JSON数据，用fastjson转换
        if (checkIn.getRemark() != null && !checkIn.getRemark().isEmpty()) {
            try {
                List<ElderFamilyVo> familyList = JSON.parseArray(checkIn.getRemark(), ElderFamilyVo.class);
                vo.setElderFamilyVoList(familyList);
            } catch (Exception e) {
                vo.setElderFamilyVoList(Collections.emptyList());
            }
        } else {
            vo.setElderFamilyVoList(Collections.emptyList());
        }

        // 5. 封装 contract —— 通过老人ID查询合同
        if (checkIn.getElderId() != null) {
            Contract contract = contractMapper.selectContractByElderId(checkIn.getElderId().intValue());
            vo.setContract(contract);
        }

        return vo;
    }

    /**
     * 申请入住
     */
    @Override
    public void applyCheckIn(CheckInApplyDto applyDto) {
        // 1. 保存/更新老人信息
        Elder elder = new Elder();
        CheckInElderDto elderDto = applyDto.getCheckInElderDto();
        if (elderDto != null) {
            BeanUtils.copyProperties(elderDto, elder);
            elder.setStatus(1); // 默认启用
            elderMapper.insert(elder);
        }

        // 2. 保存入住记录
        CheckIn checkIn = new CheckIn();
        checkIn.setElderId(elder.getId());
        if (elderDto != null) {
            checkIn.setElderName(elderDto.getName());
            checkIn.setIdCardNo(elderDto.getIdCardNo());
        }
        CheckInConfigDto configDto = applyDto.getCheckInConfigDto();
        if (configDto != null) {
            checkIn.setStartDate(configDto.getStartDate());
            checkIn.setEndDate(configDto.getEndDate());
            checkIn.setNursingLevelName(configDto.getNursingLevelName());
            if (configDto.getCode() != null) {
                checkIn.setBedNumber(configDto.getCode());
            }
        }
        // 家属信息转为JSON存入remark字段
        if (applyDto.getElderFamilyDtoList() != null && !applyDto.getElderFamilyDtoList().isEmpty()) {
            checkIn.setRemark(JSON.toJSONString(applyDto.getElderFamilyDtoList()));
        }
        checkIn.setStatus(0); // 已入住
        checkInMapper.insert(checkIn);

        // 3. 保存入住配置
        if (configDto != null) {
            CheckInConfig config = new CheckInConfig();
            BeanUtils.copyProperties(configDto, config);
            config.setCheckInId(checkIn.getId());
            checkInConfigMapper.insert(config);
        }

        // 4. 保存合同
        CheckInContractDto contractDto = applyDto.getCheckInContractDto();
        if (contractDto != null && elderDto != null) {
            Contract contract = new Contract();
            BeanUtils.copyProperties(contractDto, contract);
            contract.setElderId(elder.getId().intValue());
            contract.setElderName(elderDto.getName());
            contract.setStartDate(checkIn.getStartDate());
            contract.setEndDate(checkIn.getEndDate());
            contract.setStatus(1); // 已生效
            contract.setContractNumber("HT" + System.currentTimeMillis());
            contractMapper.insert(contract);
        }
    }

    /**
     * 查询入住列表
     * 
     * @param checkIn 入住
     * @return 入住
     */
    @Override
    public List<CheckIn> selectCheckInList(CheckIn checkIn)
    {
        return checkInMapper.selectCheckInList(checkIn);
    }

    /**
     * 新增入住
     * 
     * @param checkIn 入住
     * @return 结果
     */
    @Override
    public int insertCheckIn(CheckIn checkIn)
    {
        return checkInMapper.insert(checkIn);
    }

    /**
     * 修改入住
     * 
     * @param checkIn 入住
     * @return 结果
     */
    @Override
    public int updateCheckIn(CheckIn checkIn)
    {
        return checkInMapper.updateById(checkIn);
    }

    /**
     * 批量删除入住
     * 
     * @param ids 需要删除的入住主键
     * @return 结果
     */
    @Override
    public int deleteCheckInByIds(Long[] ids)
    {
        return checkInMapper.deleteBatchIds(Arrays.asList(ids));
    }

    /**
     * 删除入住信息
     * 
     * @param id 入住主键
     * @return 结果
     */
    @Override
    public int deleteCheckInById(Long id)
    {
        return checkInMapper.deleteById(id);
    }
}

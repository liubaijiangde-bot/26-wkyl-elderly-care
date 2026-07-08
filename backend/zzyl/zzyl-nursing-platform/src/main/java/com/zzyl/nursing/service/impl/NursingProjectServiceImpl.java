package com.zzyl.nursing.service.impl;

import java.util.List;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.zzyl.common.utils.StringUtils;
import com.zzyl.nursing.mapper.NursingProjectMapper;
import com.zzyl.nursing.domain.NursingProject;
import com.zzyl.nursing.service.INursingProjectService;

/**
 * 护理项目Service业务层处理
 *
 * @author admin
 * @date 2026-07-08
 */
@Service
public class NursingProjectServiceImpl extends ServiceImpl<NursingProjectMapper, NursingProject> implements INursingProjectService
{
    @Autowired
    private NursingProjectMapper nursingProjectMapper;

    /**
     * 查询护理项目列表
     *
     * @param nursingProject 护理项目
     * @return 护理项目
     */
    @Override
    public List<NursingProject> selectNursingProjectList(NursingProject nursingProject)
    {
        LambdaQueryWrapper<NursingProject> lqw = new LambdaQueryWrapper<NursingProject>();
        lqw.like(StringUtils.isNotBlank(nursingProject.getName()), NursingProject::getName, nursingProject.getName());
        lqw.eq(nursingProject.getStatus() != null, NursingProject::getStatus, nursingProject.getStatus());
        return this.list(lqw);
    }
}

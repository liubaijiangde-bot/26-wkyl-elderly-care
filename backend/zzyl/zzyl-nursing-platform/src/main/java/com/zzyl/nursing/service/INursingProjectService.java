package com.zzyl.nursing.service;

import java.util.List;
import com.baomidou.mybatisplus.extension.service.IService;
import com.zzyl.nursing.domain.NursingProject;

/**
 * 护理项目Service接口
 *
 * @author admin
 * @date 2026-07-08
 */
public interface INursingProjectService extends IService<NursingProject>
{
    /**
     * 查询护理项目列表
     *
     * @param nursingProject 护理项目
     * @return 护理项目集合
     */
    public List<NursingProject> selectNursingProjectList(NursingProject nursingProject);
}

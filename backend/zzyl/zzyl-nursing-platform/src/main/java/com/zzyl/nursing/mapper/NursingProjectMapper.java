package com.zzyl.nursing.mapper;

import java.util.List;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import com.zzyl.nursing.domain.NursingProject;

/**
 * 护理项目Mapper接口
 *
 * @author admin
 * @date 2026-07-08
 */
public interface NursingProjectMapper extends BaseMapper<NursingProject>
{
    /**
     * 查询护理项目列表
     *
     * @param nursingProject 护理项目
     * @return 护理项目集合
     */
    public List<NursingProject> selectNursingProjectList(NursingProject nursingProject);

}

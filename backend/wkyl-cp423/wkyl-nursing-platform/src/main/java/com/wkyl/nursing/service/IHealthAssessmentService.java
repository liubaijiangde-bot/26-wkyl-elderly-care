package com.wkyl.nursing.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.wkyl.nursing.domain.HealthAssessment;
import com.wkyl.nursing.vo.HealthAssessmentVo;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 健康评估Service接口
 *
 * @author alexis
 * @date 2026-07-10
 */
public interface IHealthAssessmentService extends IService<HealthAssessment>
{
    HealthAssessment selectHealthAssessmentById(Long id);

    List<HealthAssessment> selectHealthAssessmentList(HealthAssessment healthAssessment);

    int insertHealthAssessment(HealthAssessment healthAssessment);

    int updateHealthAssessment(HealthAssessment healthAssessment);

    int deleteHealthAssessmentByIds(Long[] ids);

    int deleteHealthAssessmentById(Long id);

    /**
     * 上传体检报告并触发AI智能评估
     *
     * @param assessment 健康评估信息（老人基础信息）
     * @param file       体检报告PDF文件
     * @return 完成的健康评估记录
     */
    HealthAssessment uploadReportAndAssess(HealthAssessment assessment, MultipartFile file);

    /**
     * 查询健康评估详情
     */
    HealthAssessmentVo selectHealthAssessmentDetailById(Long id);
}

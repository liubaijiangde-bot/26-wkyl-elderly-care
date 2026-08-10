package com.wkyl.nursing.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * 护理任务操作请求DTO
 *
 * @author ruoyi
 */
@Data
@ApiModel("护理任务操作请求")
public class NursingTaskOperationDto {

    @ApiModelProperty("护理任务ID")
    private Long taskId;

    @ApiModelProperty("取消原因（取消任务时传）")
    private String reason;

    @ApiModelProperty("执行记录（执行任务时传）")
    private String mark;

    @ApiModelProperty("执行图片（执行任务时传）")
    private String taskImage;

    @ApiModelProperty("预计服务时间（执行任务或改期时传）")
    private String estimatedServerTime;
}

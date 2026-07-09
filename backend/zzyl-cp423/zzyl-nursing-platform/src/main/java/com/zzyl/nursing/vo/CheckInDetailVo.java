package com.zzyl.nursing.vo;

import com.zzyl.nursing.domain.Contract;
import com.zzyl.nursing.vo.CheckInConfigVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.util.List;

/**
 * 入住详情VO
 */
@Data
@ApiModel("入住详情VO")
public class CheckInDetailVo {

    @ApiModelProperty("老人信息")
    private CheckInElderVo checkInElderVo;

    @ApiModelProperty("家属信息列表")
    private List<ElderFamilyVo> elderFamilyVoList;

    @ApiModelProperty("入住配置信息")
    private CheckInConfigVo checkInConfigVo;

    @ApiModelProperty("合同信息")
    private Contract contract;
}

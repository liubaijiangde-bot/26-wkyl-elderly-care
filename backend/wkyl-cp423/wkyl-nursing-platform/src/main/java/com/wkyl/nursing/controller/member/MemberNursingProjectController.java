package com.wkyl.nursing.controller.member;

import com.wkyl.common.core.domain.R;
import com.wkyl.common.core.page.TableDataInfo;
import com.wkyl.nursing.domain.NursingProject;
import com.wkyl.nursing.service.INursingProjectService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.wkyl.common.core.controller.BaseController;

import java.util.List;

/**
 * 小程序端 - 护理项目Controller
 *
 * @author alexis
 * @date 2026-07-11
 */
@Api(tags = "小程序-护理项目")
@RestController
@RequestMapping("/member/orders/project")
public class MemberNursingProjectController extends BaseController {

    @Autowired
    private INursingProjectService nursingProjectService;

    /**
     * 分页查询护理项目列表
     */
    @ApiOperation("分页查询护理项目列表")
    @GetMapping("/page")
    public TableDataInfo<List<NursingProject>> page(
            @ApiParam("项目名称") String name,
            @ApiParam("状态（0：禁用，1：启用）") Integer status) {
        startPage();
        NursingProject query = new NursingProject();
        query.setName(name);
        query.setStatus(status);
        List<NursingProject> list = nursingProjectService.selectNursingProjectList(query);
        return getDataTable(list);
    }

    /**
     * 根据编号查询护理项目信息
     */
    @ApiOperation("根据编号查询护理项目信息")
    @GetMapping("/{id}")
    public R<NursingProject> getInfo(@ApiParam("护理项目ID") @PathVariable("id") Long id) {
        return R.ok(nursingProjectService.selectNursingProjectById(id));
    }

}

package com.zzyl.nursing.controller;

import java.util.List;
import java.util.Map;
import javax.servlet.http.HttpServletResponse;

import com.zzyl.common.core.domain.R;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiImplicitParam;
import io.swagger.annotations.ApiImplicitParams;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.zzyl.common.annotation.Log;
import com.zzyl.common.core.controller.BaseController;
import com.zzyl.common.core.domain.AjaxResult;
import com.zzyl.common.enums.BusinessType;
import com.zzyl.nursing.domain.Device;
import com.zzyl.nursing.dto.DeviceDto;
import com.zzyl.nursing.service.IDeviceService;
import com.zzyl.nursing.service.IDeviceDataService;
import com.zzyl.common.utils.poi.ExcelUtil;
import com.zzyl.common.core.page.TableDataInfo;

/**
 * 智能设备Controller
 *
 * @author alexis
 * @date 2026-07-14
 */
@Api(tags = "智能设备的接口")
@RestController
@RequestMapping("/nursing/device")
public class DeviceController extends BaseController
{
    @Autowired
    private IDeviceService deviceService;

    @Autowired
    private IDeviceDataService deviceDataService;

    /**
     * 从物联网平台同步产品列表
     */
    @ApiOperation(value = "从物联网平台同步产品列表")
    @PostMapping("/syncProductList")
    public AjaxResult syncProductList() {
        deviceService.syncProductList();
        return success();
    }

    /**
     * 查询所有产品列表
     */
    @ApiOperation(value = "查询所有产品列表")
    @GetMapping("/allProduct")
    public AjaxResult allProduct() {
        return success(deviceService.allProduct());
    }

    /**
     * 注册设备
     */
    @ApiOperation(value = "注册设备")
    @PostMapping("/register")
    public AjaxResult registerDevice(@ApiParam("设备注册参数") @RequestBody DeviceDto deviceDto) {
        deviceService.registerDevice(deviceDto);
        return success();
    }

    /**
     * 查询设备列表
     */
    @PreAuthorize("@ss.hasPermi('nursing:device:list')")
    @ApiOperation("查询设备列表")
    @GetMapping("/list")
    public TableDataInfo list(@ApiParam("设备查询条件") Device device)
    {
        startPage();
        List<Device> list = deviceService.selectDeviceList(device);
        return getDataTable(list);
    }

    /**
     * 获取设备详细信息（GET 路径参数方式）
     */
    @ApiOperation("获取设备详细信息")
    @ApiImplicitParams({
            @ApiImplicitParam(name = "iotId", value = "物联网设备id", required = true, dataTypeClass = String.class)
    })
    @GetMapping("/{iotId}")
    public AjaxResult getInfo(@PathVariable("iotId") String iotId) {
        return success(deviceService.queryDeviceDetail(iotId));
    }

    /**
     * 获取设备详细信息（POST 方式，兼容前端调用）
     */
    @ApiOperation("获取设备详细信息(POST)")
    @PostMapping("/queryDeviceDetail")
    public AjaxResult queryDeviceDetail(@ApiParam("查询参数") @RequestBody Map<String, String> params) {
        String iotId = params.get("iotId");
        return success(deviceService.queryDeviceDetail(iotId));
    }

    /**
     * 查询设备上报数据
     */
    @ApiOperation("查询设备上报数据")
    @ApiImplicitParams({
            @ApiImplicitParam(name = "iotId", value = "物联网设备id", required = true, dataTypeClass = String.class)
    })
    @GetMapping("/queryServiceProperties/{iotId}")
    public AjaxResult queryServiceProperties(@PathVariable("iotId") String iotId) {
        return deviceService.queryServiceProperties(iotId);
    }

    /**
     * 查看指定产品的已发布物模型功能定义（设备详情页使用）
     */
    @ApiOperation("查看指定产品的已发布物模型中的功能定义详情")
    @PostMapping("/queryThingModelPublished")
    public AjaxResult queryThingModelPublished(@ApiParam("查询参数") @RequestBody Map<String, String> params) {
        String productKey = params.get("productKey");
        return success(deviceService.queryThingModelPublished(productKey));
    }

    /**
     * 查询设备属性运行状态（设备详情页运行状态卡片使用）
     * 从本地 device_data 表查询每个功能标识的最新数据
     */
    @ApiOperation("查询设备属性运行状态")
    @PostMapping("/queryDevicePropertyStatus")
    public AjaxResult queryDevicePropertyStatus(@ApiParam("查询参数") @RequestBody Map<String, String> params) {
        String iotId = params.get("iotId");
        return AjaxResult.success(deviceDataService.getDevicePropertyStatus(iotId));
    }

    /**
     * 修改设备
     */
    @ApiOperation("修改设备")
    @PutMapping
    public AjaxResult edit(@ApiParam("设备修改参数") @RequestBody DeviceDto deviceDto) {
        deviceService.updateDeviceByDto(deviceDto);
        return success();
    }

    /**
     * 删除设备（前端通过请求体传递iotId）
     */
    @ApiOperation("删除设备")
    @DeleteMapping
    public AjaxResult remove(@ApiParam("删除参数") @RequestBody Map<String, String> params) {
        String iotId = params.get("iotId");
        deviceService.deleteDeviceByIotId(iotId);
        return success();
    }

    /**
     * 查询产品详情(报警规则模块使用)
     */
    @ApiOperation("查询产品详情(报警规则模块使用)")
    @ApiImplicitParams({
            @ApiImplicitParam(name = "productKey", value = "产品的id", required = true, dataTypeClass = String.class)
    })
    @GetMapping("/queryProduct/{productKey}")
    public AjaxResult queryProduct(@PathVariable("productKey") String productKey) {
        return success(deviceService.queryProductDetail(productKey));
    }
}

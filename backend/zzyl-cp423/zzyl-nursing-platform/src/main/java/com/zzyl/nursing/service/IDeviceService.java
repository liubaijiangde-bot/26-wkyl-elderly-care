package com.zzyl.nursing.service;

import java.util.List;
import java.util.Map;
import com.zzyl.common.core.domain.AjaxResult;
import com.zzyl.nursing.domain.Device;
import com.zzyl.nursing.dto.DeviceDto;
import com.zzyl.nursing.vo.DeviceDetailVo;
import com.zzyl.nursing.vo.ProductVo;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * 设备Service接口
 *
 * @author alexis
 * @date 2026-07-14
 */
public interface IDeviceService extends IService<Device>
{
    /**
     * 查询设备
     *
     * @param id 设备主键
     * @return 设备
     */
    public Device selectDeviceById(Long id);

    /**
     * 查询设备列表
     *
     * @param device 设备
     * @return 设备集合
     */
    public List<Device> selectDeviceList(Device device);

    /**
     * 新增设备
     *
     * @param device 设备
     * @return 结果
     */
    public int insertDevice(Device device);

    /**
     * 修改设备
     *
     * @param device 设备
     * @return 结果
     */
    public int updateDevice(Device device);

    /**
     * 批量删除设备
     *
     * @param ids 需要删除的设备主键集合
     * @return 结果
     */
    public int deleteDeviceByIds(Long[] ids);

    /**
     * 删除设备信息
     *
     * @param id 设备主键
     * @return 结果
     */
    public int deleteDeviceById(Long id);

    /**
     * 从物联网平台同步产品列表
     */
    void syncProductList();

    /**
     * 查询所有产品列表
     *
     * @return 产品列表
     */
    List<ProductVo> allProduct();

    /**
     * 注册设备
     *
     * @param deviceDto 设备注册参数
     */
    void registerDevice(DeviceDto deviceDto);

    /**
     * 查询设备详情
     *
     * @param iotId 物联网设备id
     * @return 设备详情
     */
    DeviceDetailVo queryDeviceDetail(String iotId);

    /**
     * 查询设备上报数据
     *
     * @param iotId 物联网设备id
     * @return 设备上报数据
     */
    AjaxResult queryServiceProperties(String iotId);

    /**
     * 修改设备（含IoT平台同步）
     *
     * @param deviceDto 设备修改参数
     */
    void updateDeviceByDto(DeviceDto deviceDto);

    /**
     * 删除设备（含IoT平台同步）
     *
     * @param iotId 物联网设备id
     */
    void deleteDeviceByIotId(String iotId);

    /**
     * 查询产品详情(物模型属性，报警规则模块使用)
     *
     * @param productKey 产品id
     * @return 产品物模型信息
     */
    Object queryProductDetail(String productKey);

    /**
     * 查询产品物模型（设备详情页使用，返回前端期望的thingModelJson格式）
     *
     * @param productKey 产品id
     * @return 包含 thingModelJson 的 Map，thingModelJson 内包含 functionBlocks 数组
     */
    Map<String, Object> queryThingModelPublished(String productKey);
}

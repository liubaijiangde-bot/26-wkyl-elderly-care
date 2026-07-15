package com.zzyl.nursing.service.impl;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huaweicloud.sdk.core.exception.ConnectionException;
import com.huaweicloud.sdk.core.exception.RequestTimeoutException;
import com.huaweicloud.sdk.core.exception.ServiceResponseException;
import com.huaweicloud.sdk.iotda.v5.IoTDAClient;
import com.huaweicloud.sdk.iotda.v5.model.AddDevice;
import com.huaweicloud.sdk.iotda.v5.model.AddDeviceRequest;
import com.huaweicloud.sdk.iotda.v5.model.AddDeviceResponse;
import com.huaweicloud.sdk.iotda.v5.model.AuthInfo;
import com.huaweicloud.sdk.iotda.v5.model.DeleteDeviceRequest;
import com.huaweicloud.sdk.iotda.v5.model.DeviceShadowData;
import com.huaweicloud.sdk.iotda.v5.model.ListProductsRequest;
import com.huaweicloud.sdk.iotda.v5.model.ListProductsResponse;
import com.huaweicloud.sdk.iotda.v5.model.ProductSummary;
import com.huaweicloud.sdk.iotda.v5.model.ShowDeviceRequest;
import com.huaweicloud.sdk.iotda.v5.model.ShowDeviceResponse;
import com.huaweicloud.sdk.iotda.v5.model.ShowDeviceShadowRequest;
import com.huaweicloud.sdk.iotda.v5.model.ShowDeviceShadowResponse;
import com.huaweicloud.sdk.iotda.v5.model.ShowProductRequest;
import com.huaweicloud.sdk.iotda.v5.model.ShowProductResponse;
import com.huaweicloud.sdk.iotda.v5.model.UpdateDevice;
import com.huaweicloud.sdk.iotda.v5.model.UpdateDeviceRequest;
import com.zzyl.common.constant.CacheConstants;
import com.zzyl.common.core.domain.AjaxResult;
import com.zzyl.common.exception.base.BaseException;
import com.zzyl.common.utils.StringUtils;
import com.zzyl.nursing.domain.Device;
import com.zzyl.nursing.dto.DeviceDto;
import com.zzyl.nursing.mapper.DeviceMapper;
import com.zzyl.nursing.service.IDeviceService;
import com.zzyl.nursing.vo.DeviceDetailVo;
import com.zzyl.nursing.vo.ProductVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 设备Service业务层处理
 *
 * @author alexis
 * @date 2026-07-14
 */
@Slf4j
@Service
public class DeviceServiceImpl extends ServiceImpl<DeviceMapper, Device> implements IDeviceService
{
    @Autowired
    private DeviceMapper deviceMapper;

    @Autowired
    private RedisTemplate<String, String> redisTemplate;

    @Autowired
    private IoTDAClient client;

    /**
     * 查询设备
     */
    @Override
    public Device selectDeviceById(Long id)
    {
        return deviceMapper.selectById(id);
    }

    /**
     * 查询设备列表
     */
    @Override
    public List<Device> selectDeviceList(Device device)
    {
        return deviceMapper.selectDeviceList(device);
    }

    /**
     * 新增设备
     */
    @Override
    public int insertDevice(Device device)
    {
        return deviceMapper.insert(device);
    }

    /**
     * 修改设备
     */
    @Override
    public int updateDevice(Device device)
    {
        return deviceMapper.updateById(device);
    }

    /**
     * 批量删除设备
     */
    @Override
    public int deleteDeviceByIds(Long[] ids)
    {
        return deviceMapper.deleteBatchIds(Arrays.asList(ids));
    }

    /**
     * 删除设备信息
     */
    @Override
    public int deleteDeviceById(Long id)
    {
        return deviceMapper.deleteById(id);
    }

    /**
     * 从物联网平台同步产品列表
     */
    @Override
    public void syncProductList() {
        ListProductsRequest listProductsRequest = new ListProductsRequest();
        listProductsRequest.withLimit(50);
        ListProductsResponse response;
        try {
            response = client.listProducts(listProductsRequest);
        } catch (ServiceResponseException e) {
            log.error("物联网接口 - 查询产品列表失败, HTTP状态码:{}, 错误码:{}, 错误信息:{}",
                    e.getHttpStatusCode(), e.getErrorCode(), e.getErrorMsg());
            throw new BaseException("物联网接口 - 查询产品，同步失败");
        } catch (ConnectionException e) {
            log.error("物联网接口 - 查询产品列表，网络连接异常", e);
            throw new BaseException("物联网接口 - 查询产品，网络连接异常");
        } catch (RequestTimeoutException e) {
            log.error("物联网接口 - 查询产品列表，请求超时", e);
            throw new BaseException("物联网接口 - 查询产品，请求超时");
        }
        if (response.getHttpStatusCode() != 200) {
            throw new BaseException("物联网接口 - 查询产品，同步失败");
        }
        // 将ProductSummary直接映射为ProductVo，避免Hutool与SDK Jackson注解不一致
        List<ProductSummary> products = response.getProducts();
        List<ProductVo> productVos = products.stream().map(p -> {
            ProductVo vo = new ProductVo();
            vo.setProductKey(p.getProductId());
            vo.setProductName(p.getName());
            return vo;
        }).collect(Collectors.toList());
        redisTemplate.opsForValue().set(CacheConstants.IOT_ALL_PRODUCT_LIST, JSONUtil.toJsonStr(productVos));
    }

    /**
     * 查询所有产品列表
     */
    @Override
    public List<ProductVo> allProduct() {
        String jsonStr = redisTemplate.opsForValue().get(CacheConstants.IOT_ALL_PRODUCT_LIST);
        if (StrUtil.isEmpty(jsonStr)) {
            return Collections.emptyList();
        }
        return JSONUtil.toList(jsonStr, ProductVo.class);
    }

    /**
     * 注册设备
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void registerDevice(DeviceDto deviceDto) {
        //判断设备名称是否重复
        LambdaQueryWrapper<Device> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Device::getDeviceName, deviceDto.getDeviceName());
        if (count(queryWrapper) > 0) {
            throw new BaseException("设备名称已存在，请重新输入");
        }

        //nodeId为空时使用设备名称作为标识码
        if (StrUtil.isEmpty(deviceDto.getNodeId())) {
            deviceDto.setNodeId(deviceDto.getDeviceName());
        }

        //检验设备标识码是否重复
        LambdaQueryWrapper<Device> queryWrapperNodeId = new LambdaQueryWrapper<>();
        queryWrapperNodeId.eq(Device::getNodeId, deviceDto.getNodeId());
        if (count(queryWrapperNodeId) > 0) {
            throw new BaseException("设备标识码已存在，请重新输入");
        }

        //校验同一位置是否绑定了同一类产品
        LambdaQueryWrapper<Device> condition = new LambdaQueryWrapper<>();
        condition.eq(Device::getProductKey, deviceDto.getProductKey())
                .eq(Device::getLocationType, deviceDto.getLocationType())
                .eq(Device::getPhysicalLocationType, deviceDto.getPhysicalLocationType())
                .eq(Device::getBindingLocation, deviceDto.getBindingLocation());
        if (count(condition) > 0) {
            throw new BaseException("该老人/位置已绑定该产品，请重新选择");
        }

        //构造IoT平台注册设备请求
        AddDeviceRequest request = new AddDeviceRequest();
        AddDevice body = new AddDevice();
        body.withProductId(deviceDto.getProductKey());
        body.withDeviceName(deviceDto.getDeviceName());
        body.withNodeId(deviceDto.getNodeId());

        //设备密钥（长度8-32，仅允许字母、数字、下划线、连接符）
        String secret = UUID.randomUUID().toString().replaceAll("-", "");
        AuthInfo authInfo = new AuthInfo();
        authInfo.withAuthType("SECRET");
        authInfo.withSecret(secret);
        authInfo.withSecureAccess(true);
        body.withAuthInfo(authInfo);

        request.withBody(body);

        AddDeviceResponse response;
        try {
            response = client.addDevice(request);
        } catch (ServiceResponseException e) {
            log.error("物联网接口 - 注册设备失败, HTTP状态码:{}, 错误码:{}, 错误信息:{}",
                    e.getHttpStatusCode(), e.getErrorCode(), e.getErrorMsg());
            throw new BaseException("物联网接口 - 注册设备，调用失败");
        } catch (ConnectionException e) {
            log.error("物联网接口 - 注册设备，网络连接异常", e);
            throw new BaseException("物联网接口 - 注册设备，网络连接异常");
        } catch (RequestTimeoutException e) {
            log.error("物联网接口 - 注册设备，请求超时", e);
            throw new BaseException("物联网接口 - 注册设备，请求超时");
        }

        //设备数据保存到数据库
        Device device = BeanUtil.toBean(deviceDto, Device.class);
        device.setIotId(response.getDeviceId());
        device.setSecret(secret);
        //备注名称：优先使用nickname，为空则用deviceName
        device.setNickname(StrUtil.isNotEmpty(deviceDto.getNickname()) ? deviceDto.getNickname() : deviceDto.getDeviceName());
        try {
            save(device);
        } catch (Exception e) {
            throw new BaseException("同一个位置不能绑定同类型的产品");
        }
    }

    /**
     * 查询设备详情
     */
    @Override
    public DeviceDetailVo queryDeviceDetail(String iotId) {
        //查询数据库
        Device device = getOne(Wrappers.<Device>lambdaQuery().eq(Device::getIotId, iotId));
        if (ObjectUtil.isEmpty(device)) {
            return null;
        }

        //调用华为云物联网接口
        ShowDeviceRequest request = new ShowDeviceRequest();
        request.withDeviceId(iotId);
        ShowDeviceResponse response;
        try {
            response = client.showDevice(request);
        } catch (ServiceResponseException e) {
            log.error("物联网接口 - 查询设备详情失败, HTTP状态码:{}, 错误码:{}, 错误信息:{}",
                    e.getHttpStatusCode(), e.getErrorCode(), e.getErrorMsg());
            throw new BaseException("物联网接口 - 查询设备详情，调用失败");
        } catch (ConnectionException e) {
            log.error("物联网接口 - 查询设备详情，网络连接异常", e);
            throw new BaseException("物联网接口 - 查询设备详情，网络连接异常");
        } catch (RequestTimeoutException e) {
            log.error("物联网接口 - 查询设备详情，请求超时", e);
            throw new BaseException("物联网接口 - 查询设备详情，请求超时");
        }

        //属性拷贝
        DeviceDetailVo deviceVo = BeanUtil.toBean(device, DeviceDetailVo.class);
        deviceVo.setDeviceStatus(response.getStatus());

        // 解析激活时间，官方格式: yyyy-MM-dd'T'HH:mm:ss.SSS'Z' (含毫秒)
        String activeTimeStr = response.getActiveTime();
        if (StrUtil.isNotEmpty(activeTimeStr)) {
            try {
                LocalDateTime activeTime;
                if (activeTimeStr.contains("-")) {
                    // 格式: 2019-03-03T08:10:111.122Z
                    activeTime = LocalDateTimeUtil.parse(activeTimeStr, "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'");
                } else {
                    // 格式: 20190303T081011Z
                    activeTime = LocalDateTimeUtil.parse(activeTimeStr, "yyyyMMdd'T'HHmmss'Z'");
                }
                //日期时区转换 (UTC -> Asia/Shanghai)
                activeTime = activeTime.atZone(ZoneId.from(ZoneOffset.UTC))
                        .withZoneSameInstant(ZoneId.of("Asia/Shanghai"))
                        .toLocalDateTime();
                deviceVo.setActiveTime(activeTime);
            } catch (Exception e) {
                log.warn("解析设备激活时间失败: {}", activeTimeStr, e);
            }
        }
        return deviceVo;
    }

    /**
     * 查询设备上报数据
     */
    @Override
    public AjaxResult queryServiceProperties(String iotId) {
        ShowDeviceShadowRequest request = new ShowDeviceShadowRequest();
        request.withDeviceId(iotId);
        ShowDeviceShadowResponse response;
        try {
            response = client.showDeviceShadow(request);
        } catch (ServiceResponseException e) {
            log.error("物联网接口 - 查询设备上报数据失败, HTTP状态码:{}, 错误码:{}, 错误信息:{}",
                    e.getHttpStatusCode(), e.getErrorCode(), e.getErrorMsg());
            throw new BaseException("物联网接口 - 查询设备上报数据，调用失败");
        } catch (ConnectionException e) {
            log.error("物联网接口 - 查询设备上报数据，网络连接异常", e);
            throw new BaseException("物联网接口 - 查询设备上报数据，网络连接异常");
        } catch (RequestTimeoutException e) {
            log.error("物联网接口 - 查询设备上报数据，请求超时", e);
            throw new BaseException("物联网接口 - 查询设备上报数据，请求超时");
        }

        if (response.getHttpStatusCode() != 200) {
            throw new BaseException("物联网接口 - 查询设备上报数据，调用失败");
        }
        List<DeviceShadowData> shadow = response.getShadow();
        if (CollUtil.isEmpty(shadow)) {
            List<Object> emptyList = Collections.emptyList();
            return AjaxResult.success(emptyList);
        }
        //处理上报时间日期（设备影子事件时间格式: yyyyMMdd'T'HHmmss'Z'）
        String eventTimeStr = shadow.get(0).getReported().getEventTime();
        LocalDateTime activeTime = LocalDateTimeUtil.parse(eventTimeStr, "yyyyMMdd'T'HHmmss'Z'");
        //日期时区转换 (UTC -> Asia/Shanghai)
        LocalDateTime eventTime = activeTime.atZone(ZoneId.from(ZoneOffset.UTC))
                .withZoneSameInstant(ZoneId.of("Asia/Shanghai"))
                .toLocalDateTime();
        //构建返回数据
        cn.hutool.json.JSONObject jsonObject = JSONUtil.parseObj(shadow.get(0).getReported().getProperties());
        List<Map<String, Object>> list = new ArrayList<>();
        jsonObject.forEach((k, v) -> {
            Map<String, Object> map = new HashMap<>();
            map.put("functionId", k);
            map.put("value", v);
            map.put("eventTime", eventTime);
            list.add(map);
        });
        return AjaxResult.success(list);
    }

    /**
     * 修改设备（含IoT平台同步）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateDeviceByDto(DeviceDto deviceDto) {
        //根据id查询本地设备
        Device device = getById(deviceDto.getId());
        if (ObjectUtil.isEmpty(device)) {
            throw new BaseException("设备不存在");
        }

        //更新IoT平台设备信息
        try {
            UpdateDeviceRequest request = new UpdateDeviceRequest();
            request.withDeviceId(device.getIotId());
            UpdateDevice body = new UpdateDevice();
            body.withDeviceName(deviceDto.getDeviceName());
            body.withDescription(deviceDto.getRemark());
            request.withBody(body);
            client.updateDevice(request);
        } catch (ServiceResponseException e) {
            log.error("物联网接口 - 修改设备失败, HTTP状态码:{}, 错误码:{}, 错误信息:{}",
                    e.getHttpStatusCode(), e.getErrorCode(), e.getErrorMsg());
            throw new BaseException("物联网接口 - 修改设备，调用失败");
        } catch (ConnectionException e) {
            log.error("物联网接口 - 修改设备，网络连接异常", e);
            throw new BaseException("物联网接口 - 修改设备，网络连接异常");
        } catch (RequestTimeoutException e) {
            log.error("物联网接口 - 修改设备，请求超时", e);
            throw new BaseException("物联网接口 - 修改设备，请求超时");
        }

        //更新本地数据库
        Device updateDevice = BeanUtil.toBean(deviceDto, Device.class);
        updateDevice.setIotId(device.getIotId());
        updateDevice.setSecret(device.getSecret());
        updateDevice.setNickname(deviceDto.getDeviceName());
        try {
            updateById(updateDevice);
        } catch (Exception e) {
            throw new BaseException("同一个位置不能绑定同类型的产品");
        }
    }

    /**
     * 删除设备（含IoT平台同步）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteDeviceByIotId(String iotId) {
        //查询本地设备
        Device device = getOne(Wrappers.<Device>lambdaQuery().eq(Device::getIotId, iotId));
        if (ObjectUtil.isEmpty(device)) {
            throw new BaseException("设备不存在");
        }

        //从IoT平台删除设备
        try {
            DeleteDeviceRequest request = new DeleteDeviceRequest();
            request.withDeviceId(iotId);
            client.deleteDevice(request);
        } catch (ServiceResponseException e) {
            log.error("物联网接口 - 删除设备失败, HTTP状态码:{}, 错误码:{}, 错误信息:{}",
                    e.getHttpStatusCode(), e.getErrorCode(), e.getErrorMsg());
            throw new BaseException("物联网接口 - 删除设备，调用失败");
        } catch (ConnectionException e) {
            log.error("物联网接口 - 删除设备，网络连接异常", e);
            throw new BaseException("物联网接口 - 删除设备，网络连接异常");
        } catch (RequestTimeoutException e) {
            log.error("物联网接口 - 删除设备，请求超时", e);
            throw new BaseException("物联网接口 - 删除设备，请求超时");
        }

        //从本地数据库删除
        remove(Wrappers.<Device>lambdaQuery().eq(Device::getIotId, iotId));
    }

    /**
     * 查询产品详情(物模型属性，报警规则模块使用)
     */
    @Override
    public Object queryProductDetail(String productKey) {
        ShowProductRequest request = new ShowProductRequest();
        request.withProductId(productKey);
        try {
            ShowProductResponse response = client.showProduct(request);
            if (response.getHttpStatusCode() != 200) {
                throw new BaseException("物联网接口 - 查询产品详情，调用失败");
            }
            if (response.getServiceCapabilities() != null) {
                return response.getServiceCapabilities();
            }
            return Collections.emptyList();
        } catch (BaseException e) {
            throw e;
        } catch (ServiceResponseException e) {
            log.error("物联网接口 - 查询产品详情失败, HTTP状态码:{}, 错误码:{}, 错误信息:{}",
                    e.getHttpStatusCode(), e.getErrorCode(), e.getErrorMsg());
            throw new BaseException("物联网接口 - 查询产品详情，调用失败");
        } catch (ConnectionException e) {
            log.error("物联网接口 - 查询产品详情，网络连接异常", e);
            throw new BaseException("物联网接口 - 查询产品详情，网络连接异常");
        } catch (RequestTimeoutException e) {
            log.error("物联网接口 - 查询产品详情，请求超时", e);
            throw new BaseException("物联网接口 - 查询产品详情，请求超时");
        }
    }

    /**
     * 查询产品物模型（设备详情页使用）
     * 将华为云 serviceCapabilities 列表转换为前端期望的 thingModelJson 格式
     */
    @Override
    public Map<String, Object> queryThingModelPublished(String productKey) {
        Object detail = queryProductDetail(productKey);

        Map<String, Object> result = new HashMap<>();
        List<Map<String, Object>> functionBlocks = new ArrayList<>();
        // 汇总所有属性的标识符→中文名称映射
        Map<String, String> propertyNameMap = new HashMap<>();

        if (detail instanceof List) {
            List<?> capabilities = (List<?>) detail;
            for (Object cap : capabilities) {
                // 通过JSON序列化/反序列化将ServiceCapability转为Map
                String capJson = JSONUtil.toJsonStr(cap);
                cn.hutool.json.JSONObject capObj = JSONUtil.parseObj(capJson);
                Map<String, Object> block = new HashMap<>();
                block.put("functionBlockId", capObj.getStr("serviceId", ""));
                block.put("functionBlockName", capObj.getStr("description", capObj.getStr("serviceType", "")));

                // 提取该功能模块下的属性列表（含中文名称）
                List<Map<String, String>> properties = new ArrayList<>();
                if (capObj.containsKey("properties")) {
                    for (Object prop : capObj.getJSONArray("properties")) {
                        cn.hutool.json.JSONObject propObj = (cn.hutool.json.JSONObject) prop;
                        Map<String, String> propMap = new HashMap<>();
                        String identifier = propObj.getStr("propertyName", "");
                        String name = propObj.getStr("description", "");
                        propMap.put("identifier", identifier);
                        propMap.put("name", name);
                        properties.add(propMap);
                        // 汇总到全局映射（先出现的优先）
                        if (StringUtils.isNotEmpty(identifier) && StringUtils.isNotEmpty(name)) {
                            propertyNameMap.putIfAbsent(identifier, name);
                        }
                    }
                }
                block.put("properties", properties);
                functionBlocks.add(block);
            }
        }

        // 构建顶层 properties 数组（将所有模块的属性扁平化，供前端功能名称下拉框使用）
        List<Map<String, String>> topLevelProperties = new ArrayList<>();
        for (Map<String, Object> block : functionBlocks) {
            @SuppressWarnings("unchecked")
            List<Map<String, String>> blockProps = (List<Map<String, String>>) block.get("properties");
            if (blockProps != null) {
                topLevelProperties.addAll(blockProps);
            }
        }

        Map<String, Object> thingModel = new HashMap<>();
        thingModel.put("functionBlocks", functionBlocks);
        thingModel.put("properties", topLevelProperties);
        thingModel.put("propertyNameMap", propertyNameMap);
        result.put("thingModelJson", JSONUtil.toJsonStr(thingModel));

        return result;
    }
}

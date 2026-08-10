package com.wkyl.nursing.service.impl;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.ObjectUtils;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wkyl.common.constant.CacheConstants;
import com.wkyl.common.constant.HttpStatus;
import com.wkyl.common.core.page.TableDataInfo;
import com.wkyl.common.utils.StringUtils;
import com.wkyl.nursing.domain.Device;
import com.wkyl.nursing.dto.DeviceDataPageReqDto;
import com.wkyl.nursing.dto.IotMsgNotifyData;
import com.wkyl.nursing.mapper.DeviceMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import com.wkyl.nursing.mapper.DeviceDataMapper;
import com.wkyl.nursing.domain.DeviceData;
import com.wkyl.nursing.service.IDeviceDataService;
import com.wkyl.nursing.vo.SmartDeviceDataVo;
import com.wkyl.nursing.vo.DeviceTrendPoint;
import com.wkyl.nursing.vo.TimeDataVo;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;

import javax.validation.constraints.NotNull;

/**
 * 设备数据Service业务层处理
 *
 * @author alexis
 * @date 2026-07-14
 */
@Slf4j
@Service
public class DeviceDataServiceImpl extends ServiceImpl<DeviceDataMapper, DeviceData> implements IDeviceDataService
{
    @Autowired
    private DeviceDataMapper deviceDataMapper;

    /**
     * 查询设备数据
     *
     * @param id 设备数据主键
     * @return 设备数据
     */
    @Override
    public DeviceData selectDeviceDataById(Integer id)
    {
        return deviceDataMapper.selectById(id);
    }

    /**
     * 查询设备数据列表
     *
     * @param dto 设备数据
     * @return 设备数据
     */
    @Override
    public TableDataInfo selectDeviceDataList(DeviceDataPageReqDto dto){

        LambdaQueryWrapper<DeviceData> lambdaQueryWrapper = new LambdaQueryWrapper<>();
        Page<DeviceData> page = new Page<>(dto.getPageNum(), dto.getPageSize());

        // 按设备ID精确查询（核心过滤条件）
        if (StringUtils.isNotEmpty(dto.getIotId())) {
            lambdaQueryWrapper.eq(DeviceData::getIotId, dto.getIotId());
        }
        // 模糊查询设备名称
        if (StringUtils.isNotEmpty(dto.getDeviceName())) {
            lambdaQueryWrapper.like(DeviceData::getDeviceName, dto.getDeviceName());
        }
        // 精确查询功能标识
        if (StringUtils.isNotEmpty(dto.getFunctionId())) {
            lambdaQueryWrapper.eq(DeviceData::getFunctionId, dto.getFunctionId());
        }
        // 时间范围查询
        if (ObjectUtils.isNotEmpty(dto.getStartTime()) && ObjectUtils.isNotEmpty(dto.getEndTime())) {
            lambdaQueryWrapper.between(DeviceData::getAlarmTime, dto.getStartTime(), dto.getEndTime());
        }

        // 按上报时间倒序排列
        lambdaQueryWrapper.orderByDesc(DeviceData::getAlarmTime);

        // 分页查询
        page = page(page, lambdaQueryWrapper);

        // 封装分页对象
        return getTableDataInfo(page);

    }

    /**
     * 封装分页对象
     * @param page
     * @return
     */
    @NotNull
    private static TableDataInfo getTableDataInfo(Page<DeviceData> page) {
        TableDataInfo tableData = new TableDataInfo();
        tableData.setCode(HttpStatus.SUCCESS);
        tableData.setMsg("查询成功");
        tableData.setRows(page.getRecords());
        tableData.setTotal(page.getTotal());
        return tableData;
    }

    /**
     * 新增设备数据
     *
     * @param deviceData 设备数据
     * @return 结果
     */
    @Override
    public int insertDeviceData(DeviceData deviceData)
    {
        return deviceDataMapper.insert(deviceData);
    }

    /**
     * 修改设备数据
     *
     * @param deviceData 设备数据
     * @return 结果
     */
    @Override
    public int updateDeviceData(DeviceData deviceData)
    {
        return deviceDataMapper.updateById(deviceData);
    }

    /**
     * 批量删除设备数据
     *
     * @param ids 需要删除的设备数据主键
     * @return 结果
     */
    @Override
    public int deleteDeviceDataByIds(Integer[] ids)
    {
        return deviceDataMapper.deleteBatchIds(Arrays.asList(ids));
    }

    /**
     * 删除设备数据信息
     *
     * @param id 设备数据主键
     * @return 结果
     */
    @Override
    public int deleteDeviceDataById(Integer id)
    {
        return deviceDataMapper.deleteById(id);
    }
    @Autowired
    private DeviceMapper deviceMapper;

    @Autowired
    private RedisTemplate<String, String> redisTemplate;

    /**
     * 批量保存数据
     * @param iotMsgNotifyData
     */
    @Override
    public void batchInsertDeviceData(IotMsgNotifyData iotMsgNotifyData) {
        //判断设备是否存在
        String iotId = iotMsgNotifyData.getHeader().getDeviceId();
        Device device = deviceMapper.selectOne(Wrappers.<Device>lambdaQuery().eq(Device::getIotId, iotId));
        if(device == null){
            //日志的记录，方便后期查找问题
            log.error("设备不存在，iotId:{}",iotId);
            return;
        }
        //获取到设备上报的数据，一个设备可以有多个service
        iotMsgNotifyData.getBody().getServices().forEach(s->{

            //所有数据都已经装入到map中
            Map<String, Object> properties = s.getProperties();
            if (ObjectUtil.isEmpty(properties)){
                return;
            }
            //处理上报时间日期
            LocalDateTime eventTime =  LocalDateTimeUtil.parse(s.getEventTime(), "yyyyMMdd'T'HHmmss'Z'");
            //日期时区转换
            LocalDateTime alarmTime = eventTime.atZone(ZoneId.from(ZoneOffset.UTC))
                    .withZoneSameInstant(ZoneId.of("Asia/Shanghai"))
                    .toLocalDateTime();

            //转入多个设备数据
            List<DeviceData> deviceDataList = new ArrayList<>();

            //遍历map集合，批量新增数据
            properties.forEach((key, value)->{
                DeviceData deviceData = DeviceData.builder()
                        .iotId(iotId)
                        .deviceName(device.getDeviceName())
                        .productKey(device.getProductKey())
                        .productName(device.getProductName())
                        .functionId(key)
                        .accessLocation(device.getRemark())
                        .locationType(device.getLocationType())
                        .physicalLocationType(device.getPhysicalLocationType())
                        .deviceDescription(device.getDeviceDescription())
                        .alarmTime(alarmTime)
                        .dataValue(value + "")
                        .build();
                deviceDataList.add(deviceData);

            });

            //批量保存
            log.info("准备批量保存设备数据，iotId={}，数据条数={}", iotId, deviceDataList.size());
            try {
                boolean success = saveBatch(deviceDataList);
                log.info("saveBatch 返回结果={}，iotId={}", success, iotId);
                if (!success) {
                    log.error("saveBatch 返回 false！可能是 SqlHelper.executeBatch 内部捕获了异常，iotId={}，数据详情={}", iotId, deviceDataList);
                } else {
                    // 将最新数据同步写入Redis Hash，供报警定时任务使用
                    try {
                        for (DeviceData dd : deviceDataList) {
                            String hashKey = iotId + ":" + dd.getFunctionId();
                            redisTemplate.opsForHash().put(
                                    CacheConstants.IOT_DEVICE_LAST_DATA,
                                    hashKey,
                                    JSONUtil.toJsonStr(dd)
                            );
                        }
                    } catch (Exception redisEx) {
                        log.error("设备数据写入Redis失败，iotId={}", iotId, redisEx);
                    }
                }
            } catch (Exception e) {
                log.error("saveBatch 抛出异常，iotId={}，异常类型={}，异常消息={}", iotId, e.getClass().getName(), e.getMessage(), e);
            }

        });

    }

    /**
     * 查询设备属性运行状态（从本地数据库查询每个功能标识的最新数据）
     *
     * @param iotId 物联网设备ID
     * @return 设备属性状态列表
     */
    @Override
    public List<Map<String, Object>> getDevicePropertyStatus(String iotId) {
        if (StringUtils.isEmpty(iotId)) {
            return new ArrayList<>();
        }

        // 查询该设备的所有上报数据，按上报时间倒序
        LambdaQueryWrapper<DeviceData> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DeviceData::getIotId, iotId)
               .orderByDesc(DeviceData::getAlarmTime);
        List<DeviceData> dataList = deviceDataMapper.selectList(wrapper);

        // 按 functionId 去重，保留每个属性的最新值
        Map<String, DeviceData> latestMap = new LinkedHashMap<>();
        for (DeviceData data : dataList) {
            String functionId = data.getFunctionId();
            if (StringUtils.isNotEmpty(functionId) && !latestMap.containsKey(functionId)) {
                latestMap.put(functionId, data);
            }
        }

        // 构建返回数据，格式与前端期望一致
        List<Map<String, Object>> result = new ArrayList<>();
        for (DeviceData data : latestMap.values()) {
            Map<String, Object> map = new HashMap<>();
            map.put("functionId", data.getFunctionId());
            map.put("value", data.getDataValue());
            map.put("eventTime", data.getAlarmTime());
            result.add(map);
        }

        return result;
    }

    /**
     * 批量查询多个设备的最新数据（每个functionId取最新一条）
     */
    @Override
    public Map<String, List<SmartDeviceDataVo>> getLatestDeviceDataByIotIds(List<String> iotIds) {
        Map<String, List<SmartDeviceDataVo>> result = new HashMap<>();
        if (iotIds == null || iotIds.isEmpty()) {
            return result;
        }

        // 查询所有这些设备的数据，按上报时间倒序
        LambdaQueryWrapper<DeviceData> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(DeviceData::getIotId, iotIds)
               .orderByDesc(DeviceData::getAlarmTime);
        List<DeviceData> dataList = deviceDataMapper.selectList(wrapper);

        // 按 iotId 分组，每个 functionId 取最新一条
        Map<String, Map<String, DeviceData>> iotFunctionMap = new LinkedHashMap<>();
        for (DeviceData data : dataList) {
            String iotId = data.getIotId();
            String functionId = data.getFunctionId();
            if (StringUtils.isEmpty(iotId) || StringUtils.isEmpty(functionId)) {
                continue;
            }
            iotFunctionMap.computeIfAbsent(iotId, k -> new LinkedHashMap<>());
            Map<String, DeviceData> funcMap = iotFunctionMap.get(iotId);
            if (!funcMap.containsKey(functionId)) {
                funcMap.put(functionId, data);
            }
        }

        // 转换为 SmartDeviceDataVo
        for (Map.Entry<String, Map<String, DeviceData>> entry : iotFunctionMap.entrySet()) {
            List<SmartDeviceDataVo> voList = new ArrayList<>();
            for (DeviceData data : entry.getValue().values()) {
                SmartDeviceDataVo vo = new SmartDeviceDataVo();
                vo.setId(data.getId());
                vo.setIotId(data.getIotId());
                vo.setDeviceName(data.getDeviceName());
                vo.setNickname(data.getNickname());
                vo.setProductKey(data.getProductKey());
                vo.setProductName(data.getProductName());
                vo.setFunctionId(data.getFunctionId());
                vo.setAccessLocation(data.getAccessLocation());
                vo.setLocationType(data.getLocationType());
                vo.setPhysicalLocationType(data.getPhysicalLocationType());
                vo.setDeviceDescription(data.getDeviceDescription());
                vo.setDataValue(data.getDataValue());
                vo.setAlarmTime(data.getAlarmTime());
                vo.setCreateTime(data.getCreateTime());
                vo.setUpdateTime(data.getUpdateTime());
                vo.setRemark(data.getRemark());
                voList.add(vo);
            }
            result.put(entry.getKey(), voList);
        }

        return result;
    }

    /**
     * 按小时统计某设备某功能在某天的数据
     */
    @Override
    public List<TimeDataVo> queryDeviceDataListByDay(String iotId, String functionId, String queryDate) {
        List<TimeDataVo> result = new ArrayList<>();
        if (StringUtils.isEmpty(iotId) || StringUtils.isEmpty(functionId) || StringUtils.isEmpty(queryDate)) {
            // 返回24小时的空数据
            for (int i = 0; i < 24; i++) {
                result.add(new TimeDataVo(String.format("%02d:00", i), 0.0));
            }
            return result;
        }

        // 解析查询日期
        LocalDate queryLocalDate;
        try {
            queryLocalDate = LocalDate.parse(queryDate, DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        } catch (Exception e) {
            log.warn("解析查询日期失败: {}", queryDate, e);
            return result;
        }

        // 查询该设备该功能在当天的所有数据
        LocalDateTime startOfDay = queryLocalDate.atStartOfDay();
        LocalDateTime endOfDay = queryLocalDate.atTime(LocalTime.MAX);

        LambdaQueryWrapper<DeviceData> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DeviceData::getIotId, iotId)
               .eq(DeviceData::getFunctionId, functionId)
               .between(DeviceData::getAlarmTime, startOfDay, endOfDay)
               .orderByAsc(DeviceData::getAlarmTime);
        List<DeviceData> dataList = deviceDataMapper.selectList(wrapper);

        // 按小时分组取平均值（每小时取最后一个值作为该小时的代表值）
        Map<Integer, Double> hourlyValues = new HashMap<>();
        for (DeviceData data : dataList) {
            if (data.getAlarmTime() != null && data.getDataValue() != null) {
                int hour = data.getAlarmTime().getHour();
                try {
                    double value = Double.parseDouble(data.getDataValue());
                    hourlyValues.put(hour, value);
                } catch (NumberFormatException ignored) {
                }
            }
        }

        // 构建24小时数据
        for (int i = 0; i < 24; i++) {
            Double value = hourlyValues.getOrDefault(i, 0.0);
            result.add(new TimeDataVo(String.format("%02d:00", i), value));
        }

        return result;
    }

    /**
     * 按天统计某设备某功能在某一周的数据
     */
    @Override
    public List<TimeDataVo> queryDeviceDataListByWeek(String iotId, String functionId, String queryDate) {
        List<TimeDataVo> result = new ArrayList<>();
        if (StringUtils.isEmpty(iotId) || StringUtils.isEmpty(functionId) || StringUtils.isEmpty(queryDate)) {
            return result;
        }

        // 解析查询日期
        LocalDate queryLocalDate;
        try {
            queryLocalDate = LocalDate.parse(queryDate, DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        } catch (Exception e) {
            log.warn("解析查询日期失败: {}", queryDate, e);
            return result;
        }

        // 计算该日期所在周的周一和周日
        LocalDate monday = queryLocalDate.with(java.time.DayOfWeek.MONDAY);
        LocalDate sunday = monday.plusDays(6);

        // 查询这一周的数据
        LocalDateTime startOfWeek = monday.atStartOfDay();
        LocalDateTime endOfWeek = sunday.atTime(LocalTime.MAX);

        LambdaQueryWrapper<DeviceData> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DeviceData::getIotId, iotId)
               .eq(DeviceData::getFunctionId, functionId)
               .between(DeviceData::getAlarmTime, startOfWeek, endOfWeek)
               .orderByAsc(DeviceData::getAlarmTime);
        List<DeviceData> dataList = deviceDataMapper.selectList(wrapper);

        // 按天分组取平均值
        Map<LocalDate, Double> dailyValues = new HashMap<>();
        for (DeviceData data : dataList) {
            if (data.getAlarmTime() != null && data.getDataValue() != null) {
                LocalDate dataDate = data.getAlarmTime().toLocalDate();
                try {
                    double value = Double.parseDouble(data.getDataValue());
                    dailyValues.put(dataDate, value);
                } catch (NumberFormatException ignored) {
                }
            }
        }

        // 构建7天数据
        DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("MM.dd");
        for (int i = 0; i < 7; i++) {
            LocalDate currentDate = monday.plusDays(i);
            Double value = dailyValues.getOrDefault(currentDate, 0.0);
            result.add(new TimeDataVo(currentDate.format(dateFormatter), value));
        }

        return result;
    }
    /**
     * AI健康分析：按时间范围查询设备时序数据（原生SQL解析 alarm_time）
     */
    @Override
    public List<DeviceTrendPoint> selectDeviceTrend(String iotId, LocalDateTime start, LocalDateTime end) {
        if (StringUtils.isEmpty(iotId) || start == null || end == null) {
            return new ArrayList<>();
        }
        return deviceDataMapper.selectDeviceTrend(iotId, start, end);
    }

    /**
     * AI健康分析：查询设备具备的功能标识及最近上报时间
     */
    @Override
    public List<Map<String, Object>> selectDeviceFunctions(String iotId) {
        if (StringUtils.isEmpty(iotId)) {
            return new ArrayList<>();
        }
        return deviceDataMapper.selectDeviceFunctions(iotId);
    }
}
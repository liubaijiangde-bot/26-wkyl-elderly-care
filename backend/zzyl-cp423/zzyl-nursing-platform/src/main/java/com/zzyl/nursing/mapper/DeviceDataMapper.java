package com.zzyl.nursing.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import java.util.List;
import com.zzyl.nursing.domain.DeviceData;
import com.zzyl.nursing.vo.DeviceTrendPoint;
import org.apache.ibatis.annotations.Param;
import java.time.LocalDateTime;
import java.util.Map;

/**
 * 设备数据Mapper接口
 * 
 * @author alexis
 * @date 2026-07-14
 */
@Mapper
public interface DeviceDataMapper extends BaseMapper<DeviceData>
{
    /**
     * 查询设备数据
     * 
     * @param id 设备数据主键
     * @return 设备数据
     */
    public DeviceData selectDeviceDataById(Integer id);

    /**
     * 查询设备数据列表
     * 
     * @param deviceData 设备数据
     * @return 设备数据集合
     */
    public List<DeviceData> selectDeviceDataList(DeviceData deviceData);

    /**
     * 新增设备数据
     * 
     * @param deviceData 设备数据
     * @return 结果
     */
    public int insertDeviceData(DeviceData deviceData);

    /**
     * 修改设备数据
     * 
     * @param deviceData 设备数据
     * @return 结果
     */
    public int updateDeviceData(DeviceData deviceData);

    /**
     * 删除设备数据
     * 
     * @param id 设备数据主键
     * @return 结果
     */
    public int deleteDeviceDataById(Integer id);

    /**
     * 批量删除设备数据
     * 
     * @param ids 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteDeviceDataByIds(Integer[] ids);

    /**
     * AI健康分析：按时间范围查询设备时序数据（原生SQL解析 alarm_time，兼容ISO/标准格式）
     *
     * @param iotId 物联网设备ID
     * @param start 开始时间
     * @param end   结束时间
     * @return 时序数据点列表
     */
    List<DeviceTrendPoint> selectDeviceTrend(@Param("iotId") String iotId,
                                             @Param("start") LocalDateTime start,
                                             @Param("end") LocalDateTime end);

    /**
     * AI健康分析：查询设备具备的功能标识及最近上报时间
     *
     * @param iotId 物联网设备ID
     * @return functionId -> lastTime 列表
     */
    List<Map<String, Object>> selectDeviceFunctions(@Param("iotId") String iotId);
}
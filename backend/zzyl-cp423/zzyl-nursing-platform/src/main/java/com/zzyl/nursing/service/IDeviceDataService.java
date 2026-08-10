package com.zzyl.nursing.service;

import java.util.List;
import java.util.Map;

import com.zzyl.common.core.page.TableDataInfo;
import com.zzyl.nursing.domain.DeviceData;
import com.baomidou.mybatisplus.extension.service.IService;
import com.zzyl.nursing.dto.DeviceDataPageReqDto;
import com.zzyl.nursing.dto.IotMsgNotifyData;
import com.zzyl.nursing.vo.SmartDeviceDataVo;
import com.zzyl.nursing.vo.TimeDataVo;
import com.zzyl.nursing.vo.DeviceTrendPoint;
import java.time.LocalDateTime;

/**
 * 设备数据Service接口
 *
 * @author alexis
 * @date 2026-07-14
 */
public interface IDeviceDataService extends IService<DeviceData> {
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
     * @param deviceDataPageReqDto 设备数据
     * @return 设备数据集合
     */
    public TableDataInfo selectDeviceDataList(DeviceDataPageReqDto deviceDataPageReqDto);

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
     * 批量删除设备数据
     *
     * @param ids 需要删除的设备数据主键集合
     * @return 结果
     */
    public int deleteDeviceDataByIds(Integer[] ids);

    /**
     * 删除设备数据信息
     *
     * @param id 设备数据主键
     * @return 结果
     */
    public int deleteDeviceDataById(Integer id);

    /**
     * 批量保存数据
     *
     * @param iotMsgNotifyData
     */
    void batchInsertDeviceData(IotMsgNotifyData iotMsgNotifyData);

    /**
     * 查询设备属性运行状态（从本地数据库查询每个功能标识的最新数据）
     *
     * @param iotId 物联网设备ID
     * @return 设备属性状态列表，每项包含 functionId/value/eventTime
     */
    List<Map<String, Object>> getDevicePropertyStatus(String iotId);

    /**
     * 批量查询多个设备的最新数据（每个functionId取最新一条）
     *
     * @param iotIds 设备ID集合
     * @return iotId -> 最新数据列表的映射
     */
    Map<String, List<SmartDeviceDataVo>> getLatestDeviceDataByIotIds(List<String> iotIds);

    /**
     * 按小时统计某设备某功能在某天的数据
     *
     * @param iotId      设备ID
     * @param functionId 功能标识
     * @param queryDate  查询日期（格式：yyyy-MM-dd）
     * @return 每小时平均值列表
     */
    List<TimeDataVo> queryDeviceDataListByDay(String iotId, String functionId, String queryDate);

    /**
     * 按天统计某设备某功能在某一周的数据
     *
     * @param iotId      设备ID
     * @param functionId 功能标识
     * @param queryDate  查询参考日期（格式：yyyy-MM-dd），取该日期所在周的7天数据
     * @return 每天平均值列表
     */
    List<TimeDataVo> queryDeviceDataListByWeek(String iotId, String functionId, String queryDate);

    /**
     * AI健康分析：按时间范围查询设备时序数据（原生SQL解析 alarm_time，兼容ISO/标准格式）
     *
     * @param iotId 物联网设备ID
     * @param start 开始时间
     * @param end   结束时间
     * @return 时序数据点列表
     */
    List<DeviceTrendPoint> selectDeviceTrend(String iotId, LocalDateTime start, LocalDateTime end);

    /**
     * AI健康分析：查询设备具备的功能标识及最近上报时间
     *
     * @param iotId 物联网设备ID
     * @return functionId -> lastTime 列表
     */
    List<Map<String, Object>> selectDeviceFunctions(String iotId);
}
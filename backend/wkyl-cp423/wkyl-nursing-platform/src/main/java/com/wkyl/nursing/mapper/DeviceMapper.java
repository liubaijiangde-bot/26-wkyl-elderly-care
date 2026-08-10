package com.wkyl.nursing.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import java.util.List;
import com.wkyl.nursing.domain.Device;

/**
 * 设备Mapper接口
 * 
 * @author alexis
 * @date 2026-07-14
 */
@Mapper
public interface DeviceMapper extends BaseMapper<Device>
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
     * 删除设备
     * 
     * @param id 设备主键
     * @return 结果
     */
    public int deleteDeviceById(Long id);

    /**
     * 批量删除设备
     *
     * @param ids 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteDeviceByIds(Long[] ids);

    /**
     * 根据楼层ID查询该楼层下所有设备（包括房间设备和床位设备）
     *
     * @param floorId 楼层ID
     * @return 设备集合
     */
    public List<Device> selectDevicesByFloorId(Long floorId);

    /**
     * 根据IoT设备ID查询绑定的护理员ID列表（随时设备，直接绑定老人）
     *
     * @param iotId IoT设备ID
     * @return 护理员ID列表
     */
    List<Long> selectNursingIdsByIotIdWithElder(String iotId);

    /**
     * 根据IoT设备ID查询绑定的护理员ID列表（固定设备，通过床位->老人关联）
     *
     * @param iotId IoT设备ID
     * @return 护理员ID列表
     */
    List<Long> selectNursingIdsByIotIdWithBed(String iotId);
}

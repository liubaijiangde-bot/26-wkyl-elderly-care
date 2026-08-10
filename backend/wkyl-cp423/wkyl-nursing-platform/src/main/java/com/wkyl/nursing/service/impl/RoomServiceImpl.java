package com.wkyl.nursing.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.wkyl.nursing.domain.Device;
import com.wkyl.nursing.domain.Room;
import com.wkyl.nursing.mapper.DeviceMapper;
import com.wkyl.nursing.mapper.RoomMapper;
import com.wkyl.nursing.service.IDeviceDataService;
import com.wkyl.nursing.service.IRoomService;
import com.wkyl.nursing.vo.BedVo;
import com.wkyl.nursing.vo.RoomVo;
import com.wkyl.nursing.vo.SmartDeviceDataVo;
import com.wkyl.nursing.vo.SmartDeviceVo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 房间Service业务层处理
 *
 * @author ruoyi
 * @date 2024-04-26
 */
@Service
public class RoomServiceImpl extends ServiceImpl<RoomMapper, Room> implements IRoomService {
    @Autowired
    private RoomMapper roomMapper;

    @Autowired
    private DeviceMapper deviceMapper;

    @Autowired
    private IDeviceDataService deviceDataService;

    /**
     * 查询房间
     *
     * @param id 房间主键
     * @return 房间
     */
    @Override
    public Room selectRoomById(Long id) {
        return getById(id);
    }

    /**
     * 查询房间列表
     *
     * @param room 房间
     * @return 房间
     */
    @Override
    public List<Room> selectRoomList(Room room) {
        return roomMapper.selectRoomList(room);
    }

    /**
     * 新增房间
     *
     * @param room 房间
     * @return 结果
     */
    @Override
    public int insertRoom(Room room) {
        return save(room) ? 1 : 0;
    }

    /**
     * 修改房间
     *
     * @param room 房间
     * @return 结果
     */
    @Override
    public int updateRoom(Room room) {
        return updateById(room) ? 1 : 0;
    }

    /**
     * 批量删除房间
     *
     * @param ids 需要删除的房间主键
     * @return 结果
     */
    @Override
    public int deleteRoomByIds(Long[] ids) {
        return removeByIds(Arrays.asList(ids)) ? 1 : 0;
    }

    /**
     * 根据楼层 id 获取房间视图对象列表
     *
     * @param floorId
     * @return
     */
    @Override
    public List<RoomVo> getRoomsByFloorId(Long floorId) {
        return roomMapper.selectByFloorId(floorId);
    }


    /**
     * 获取所有房间（负责老人）
     *
     * @param floorId
     * @return
     */
    @Override
    public List<RoomVo> getRoomsWithNurByFloorId(Long floorId) {
        return roomMapper.selectByFloorIdWithNur(floorId);
    }

    /**
     * 按照房间id查询楼层、房间、价格
     *
     * @param id
     * @return
     */
    @Override
    public RoomVo getRoomById(Long id) {
        return roomMapper.getRoomById(id);
    }

    /**
     * 获取房间中的智能设备及数据（智能床位）
     *
     * @param floorId 楼层ID
     * @return 房间列表（含设备和设备数据）
     */
    @Override
    public List<RoomVo> getRoomsWithDeviceByFloorId(Long floorId) {
        // 1. 获取该楼层的房间和床位信息
        List<RoomVo> roomList = roomMapper.selectByFloorId(floorId);
        if (roomList == null || roomList.isEmpty()) {
            return Collections.emptyList();
        }

        // 2. 查询该楼层下所有设备
        List<Device> devices = deviceMapper.selectDevicesByFloorId(floorId);
        if (devices == null || devices.isEmpty()) {
            return roomList;
        }

        // 3. 获取所有设备的 iotId 列表
        List<String> iotIds = devices.stream()
                .map(Device::getIotId)
                .filter(id -> id != null && !id.isEmpty())
                .collect(Collectors.toList());

        // 4. 批量查询所有设备的最新数据
        Map<String, List<SmartDeviceDataVo>> deviceDataMap =
                deviceDataService.getLatestDeviceDataByIotIds(iotIds);

        // 5. 构建 iotId -> Device 的映射
        Map<String, Device> deviceMap = devices.stream()
                .collect(Collectors.toMap(Device::getIotId, d -> d, (a, b) -> a));

        // 6. 构建设备VO，按绑定位置分组
        // physicalLocationType: 0=楼层, 1=房间, 2=床位
        for (RoomVo room : roomList) {
            List<SmartDeviceVo> roomDevices = new ArrayList<>();

            // 查找该房间的设备 (physicalLocationType=1, bindingLocation=room.id)
            for (Device device : devices) {
                if (device.getPhysicalLocationType() != null
                        && device.getPhysicalLocationType() == 1
                        && device.getBindingLocation() != null
                        && device.getBindingLocation().equals(room.getId())) {
                    SmartDeviceVo deviceVo = buildDeviceVo(device, deviceDataMap);
                    roomDevices.add(deviceVo);
                }
            }
            room.setDeviceVos(roomDevices);

            // 查找每个床位的设备 (physicalLocationType=2, bindingLocation=bed.id)
            if (room.getBedVoList() != null) {
                for (BedVo bed : room.getBedVoList()) {
                    List<SmartDeviceVo> bedDevices = new ArrayList<>();
                    for (Device device : devices) {
                        if (device.getPhysicalLocationType() != null
                                && device.getPhysicalLocationType() == 2
                                && device.getBindingLocation() != null
                                && bed.getId() != null
                                && device.getBindingLocation().equals(bed.getId())) {
                            SmartDeviceVo deviceVo = buildDeviceVo(device, deviceDataMap);
                            bedDevices.add(deviceVo);
                        }
                    }
                    bed.setDeviceVos(bedDevices);
                }
            }
        }

        return roomList;
    }

    /**
     * 构建 SmartDeviceVo
     */
    private SmartDeviceVo buildDeviceVo(Device device, Map<String, List<SmartDeviceDataVo>> deviceDataMap) {
        SmartDeviceVo vo = new SmartDeviceVo();
        vo.setId(device.getId());
        vo.setIotId(device.getIotId());
        vo.setDeviceName(device.getDeviceName());
        vo.setProductKey(device.getProductKey());
        vo.setProductName(device.getProductName());

        // 设置设备数据
        List<SmartDeviceDataVo> dataVos = deviceDataMap.get(device.getIotId());
        vo.setDeviceDataVos(dataVos != null ? dataVos : Collections.emptyList());

        return vo;
    }
}

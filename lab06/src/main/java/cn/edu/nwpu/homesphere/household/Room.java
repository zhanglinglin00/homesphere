package cn.edu.nwpu.homesphere.household;

import cn.edu.nwpu.homesphere.device.Device;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * 家庭中的物理房间，包含名称、面积以及当前放置的智能设备。
 *
 * <p>房间相等关系按房间 ID 判断；设备集合访问器保留 lab02 中可直接管理集合的
 * API，调用方可通过 CRUD 方法或兼容的列表访问方式维护设备。</p>
 */
public class Room {
    /** 房间唯一标识符。 */
    private int roomId;
    /** 房间显示名称。 */
    private String name;
    /** 房间面积，单位平方米。 */
    private double area;
    /** 房间包含的设备对象列表。 */
    private List<Device> devices = new ArrayList<>();

    /** 创建没有初始属性的房间。 */
    public Room() { }

    /**
     * 创建房间及其基本信息。
     * @param roomId 房间 ID
     * @param name 房间名称
     * @param area 房间面积，平方米
     */
    public Room(int roomId, String name, double area) {
        this.roomId = roomId;
        this.name = name;
        this.area = area;
    }

    /** @return 房间 ID */
    public int getRoomId() { return roomId; }
    /** @param roomId 新房间 ID */
    public void setRoomId(int roomId) { this.roomId = roomId; }
    /** @return 房间名称 */
    public String getName() { return name; }
    /** @param name 新房间名称 */
    public void setName(String name) { this.name = name; }
    /** @return 房间面积，平方米 */
    public double getArea() { return area; }
    /** @param area 新房间面积，平方米 */
    public void setArea(double area) { this.area = area; }

    /**
     * 将设备加入房间。
     * @param device 要加入的设备
     */
    public void addDevice(Device device) { devices.add(device); }

    /**
     * 按设备 ID 移除房间内首个匹配设备。
     * @param deviceId 待移除设备 ID
     */
    public void removeDevice(int deviceId) {
        Iterator<Device> iterator = devices.iterator();
        while (iterator.hasNext()) {
            if (iterator.next().getDeviceId() == deviceId) {
                iterator.remove();
                return;
            }
        }
    }

    /** @return 房间设备列表（lab02 兼容 API，列表可修改） */
    public List<Device> getDevices() { return devices; }

    /**
     * 按设备 ID 查找房间内设备。
     * @param deviceId 设备 ID
     * @return 匹配设备；未找到时为 null
     */
    public Device getDeviceById(int deviceId) {
        for (Device device : devices) {
            if (device.getDeviceId() == deviceId) return device;
        }
        return null;
    }

    /** @return 房间 ID 的散列值 */
    @Override public int hashCode() { return Integer.hashCode(roomId); }

    /**
     * 判断两个房间是否为同一房间。
     * @param obj 待比较对象
     * @return 对象类型相同且 roomId 相同则为 true
     */
    @Override public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        return roomId == ((Room) obj).roomId;
    }

    /** @return 包含房间属性的文本描述 */
    @Override public String toString() {
        return "Room{roomId=" + roomId + ", name='" + name + "', area=" + area + "}";
    }
}

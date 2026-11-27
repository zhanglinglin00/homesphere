package cn.edu.nwpu.homesphere.device;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 设备制造商信息及其设备创建能力。
 *
 * <p>制造商充当工厂方法模式中的创建者上下文，并将创建任务委托给具体
 * {@link DeviceFactory} 子类。默认制造商支持项目中的四种产品；可使用
 * {@link #registerFactory(DeviceType, DeviceFactory)} 配置不同的产品能力。</p>
 * <p>为维持 lab02 API，制造商仍可独立保存设备集合，但通过工厂创建设备时不会
 * 自动登记到该集合，这与旧版行为一致。</p>
 */
public class Manufacturer {
    /** 制造商唯一标识。 */
    private int manufacturerId;
    /** 制造商名称。 */
    private String name;
    /** 制造商支持的通信协议描述。 */
    private String protocols;
    /** 此制造商显式关联的设备集合。 */
    private final List<Device> devices = new ArrayList<>();
    /** 当前制造商支持的各类具体创建者。 */
    private final Map<DeviceType, DeviceFactory> factories = new EnumMap<>(DeviceType.class);

    /** 创建未配置基本信息、但支持全部内置设备类型的制造商。 */
    public Manufacturer() {
        registerDefaultFactories();
    }

    /**
     * 创建可生产所有内置设备类型的制造商。
     *
     * @param manufacturerId 制造商 ID
     * @param name 制造商名称
     * @param protocols 通信协议
     */
    public Manufacturer(int manufacturerId, String name, String protocols) {
        this();
        this.manufacturerId = manufacturerId;
        this.name = name;
        this.protocols = protocols;
    }

    private void registerDefaultFactories() {
        factories.put(DeviceType.AIR_CONDITIONER, new AirConditionerFactory());
        factories.put(DeviceType.LIGHT_BULB, new LightBulbFactory());
        factories.put(DeviceType.SMART_LOCK, new SmartLockFactory());
        factories.put(DeviceType.BATHROOM_SCALE, new BathroomScaleFactory());
    }

    /** @return 制造商 ID */
    public int getManufacturerId() { return manufacturerId; }
    /** @param manufacturerId 制造商 ID */
    public void setManufacturerId(int manufacturerId) { this.manufacturerId = manufacturerId; }
    /** @return 制造商名称 */
    public String getName() { return name; }
    /** @param name 制造商名称 */
    public void setName(String name) { this.name = name; }
    /** @return 通信协议说明 */
    public String getProtocols() { return protocols; }
    /** @param protocols 通信协议说明 */
    public void setProtocols(String protocols) { this.protocols = protocols; }

    /**
     * 注册或替换该制造商对某设备类型的具体创建者。
     *
     * @param type 设备类型
     * @param factory 对应的具体工厂
     */
    public void registerFactory(DeviceType type, DeviceFactory factory) {
        factories.put(Objects.requireNonNull(type, "设备类型不能为空"),
                Objects.requireNonNull(factory, "具体工厂不能为空"));
    }

    /**
     * 移除制造商对某类产品的创建能力。
     *
     * @param type 要禁用的设备类型
     */
    public void unregisterFactory(DeviceType type) {
        factories.remove(Objects.requireNonNull(type, "设备类型不能为空"));
    }

    /**
     * 由制造商选择具体创建者，创建指定设备。
     *
     * @param type 设备类型
     * @param deviceId 设备 ID
     * @param deviceName 设备名称
     * @return 已关联本制造商的新设备
     * @throws IllegalArgumentException 若类型为空或当前制造商不支持该类型
     */
    public Device createDevice(DeviceType type, int deviceId, String deviceName) {
        Objects.requireNonNull(type, "设备类型不能为空");
        DeviceFactory factory = factories.get(type);
        if (factory == null) {
            throw new IllegalArgumentException("制造商 " + name + " 不支持设备类型 " + type);
        }
        return factory.create(deviceId, deviceName, this);
    }

    /** @return 已登记设备的浅拷贝列表 */
    public List<Device> getDevices() { return new ArrayList<>(devices); }
    /** @param device 要登记的设备 */
    public void addDevice(Device device) { devices.add(Objects.requireNonNull(device)); }
    /** @param device 要移除的设备 */
    public void removeDevice(Device device) { devices.remove(device); }

    /** @return 不含设备对象图的制造商描述 */
    @Override
    public String toString() {
        return "Manufacturer{manufacturerId=" + manufacturerId + ", name='" + name
                + "', protocols='" + protocols + "'}";
    }
}

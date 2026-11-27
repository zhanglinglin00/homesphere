package cn.edu.nwpu.homesphere.device;

/**
 * 工厂可创建的智能设备类型。
 *
 * <p>该枚举为 UI 与工厂之间提供稳定的设备类型标识，避免调用方直接依赖具体实现类。</p>
 */
public enum DeviceType {
    /** 空调设备。 */
    AIR_CONDITIONER,
    /** 智能灯泡。 */
    LIGHT_BULB,
    /** 智能门锁。 */
    SMART_LOCK,
    /** 浴室体重秤。 */
    BATHROOM_SCALE
}

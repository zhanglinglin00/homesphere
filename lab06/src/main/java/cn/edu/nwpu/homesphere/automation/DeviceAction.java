package cn.edu.nwpu.homesphere.automation;

import cn.edu.nwpu.homesphere.device.AirConditioner;
import cn.edu.nwpu.homesphere.device.Device;
import cn.edu.nwpu.homesphere.device.LightBulb;
import cn.edu.nwpu.homesphere.device.SmartLock;

/**
 * 自动化场景中的单个设备命令。
 *
 * <p>执行时校验具体设备类别和参数，拒绝不支持的命令，避免默默忽略配置错误。</p>
 */
public class DeviceAction {
    /** 标准命令名，如 powerOn、setBrightness。 */
    private String command;
    /** 命令参数的字符串表示；无参数操作可为空。 */
    private String parameters;
    /** 目标设备。 */
    private Device device;

    /** 创建供旧版调用或序列化使用的空操作。 */
    public DeviceAction() { }

    /**
     * 创建设备动作。
     * @param command 命令标识
     * @param parameters 命令参数
     * @param device 目标设备
     */
    public DeviceAction(String command, String parameters, Device device) {
        this.command = command;
        this.parameters = parameters;
        this.device = device;
    }
    /** @return 命令名 */
    public String getCommand() { return command; }
    /** @param command 命令名 */
    public void setCommand(String command) { this.command = command; }
    /** @return 参数字符串 */
    public String getParameters() { return parameters; }
    /** @param parameters 参数字符串 */
    public void setParameters(String parameters) { this.parameters = parameters; }
    /** @return 目标设备 */
    public Device getDevice() { return device; }
    /** @param device 目标设备 */
    public void setDevice(Device device) { this.device = device; }

    /**
     * 执行命令，并将控制结果交给设备实现。
     * @throws IllegalStateException 目标设备或命令无效、不兼容
     * @throws IllegalArgumentException 命令参数格式无效
     */
    public void execute() {
        if (device == null) throw new IllegalStateException("设备动作未绑定设备");
        String value = parameters == null ? "" : parameters.trim();
        switch (command == null ? "" : command) {
            case "powerOn" -> device.powerOn();
            case "powerOff" -> device.powerOff();
            case "setTemperature" -> {
                require(AirConditioner.class);
                ((AirConditioner) device).setTargetTemp(Double.parseDouble(value));
            }
            case "setBrightness" -> {
                require(LightBulb.class);
                ((LightBulb) device).setBrightness(Integer.parseInt(value));
            }
            case "setColorTemp" -> {
                require(LightBulb.class);
                ((LightBulb) device).setColorTemp(Integer.parseInt(value));
            }
            case "setLocked" -> {
                require(SmartLock.class);
                if (!"true".equalsIgnoreCase(value) && !"false".equalsIgnoreCase(value))
                    throw new IllegalArgumentException("锁定状态参数必须为 true 或 false");
                ((SmartLock) device).setLocked(Boolean.parseBoolean(value));
            }
            default -> throw new IllegalArgumentException("不支持的设备命令：" + command);
        }
    }

    private void require(Class<?> expected) {
        if (!expected.isInstance(device))
            throw new IllegalStateException("命令 " + command + " 不适用于 " + device.getClass().getSimpleName());
    }

    /** @return 操作描述 */
    @Override public String toString() {
        return "DeviceAction{command='" + command + "', parameters='" + parameters
                + "', deviceId=" + (device == null ? "null" : device.getDeviceId()) + "}";
    }
}

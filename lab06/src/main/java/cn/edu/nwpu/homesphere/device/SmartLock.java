package cn.edu.nwpu.homesphere.device;

import cn.edu.nwpu.homesphere.energy.RunningLog;
import com.alibaba.fastjson2.JSONObject;

import java.util.Date;

/** 带锁定状态与电池状态的智能门锁。 */
public class SmartLock extends Device {
    /** true 表示当前处于锁定状态。 */
    private boolean isLocked;
    /** 电池剩余百分比。 */
    private int batteryLevel;
    /** 创建默认门锁。 */
    public SmartLock() { }
    /**
     * 创建门锁。
     * @param deviceId 设备 ID
     * @param name 设备名称
     * @param manufacturer 制造商
     */
    public SmartLock(int deviceId, String name, Manufacturer manufacturer) {
        super(deviceId, name, manufacturer);
    }
    /** @return 是否已锁定 */
    public boolean isLocked() { return isLocked; }
    /**
     * 设置锁定状态并生成运行日志。
     * @param locked true 表示上锁
     */
    public void setLocked(boolean locked) {
        isLocked = locked;
        addRunningLog(new RunningLog(new Date(), "setLocked: " + (locked ? "locked" : "unlocked"),
                RunningLog.Type.INFO, ""));
    }
    /** @return 电池余量百分比 */
    public int getBatteryLevel() { return batteryLevel; }
    /**
     * 设置电池余量。
     * @param batteryLevel 0 至 100
     */
    public void setBatteryLevel(int batteryLevel) {
        if (batteryLevel < 0 || batteryLevel > 100) throw new IllegalArgumentException("电量必须为 0 至 100");
        this.batteryLevel = batteryLevel;
    }
    @Override protected void appendDeviceJson(JSONObject json) {
        json.put("locked", isLocked);
        json.put("batteryLevel", batteryLevel);
    }
    /** {@inheritDoc} */
    @Override public SmartLock parseFromJsonString(String source) {
        super.parseFromJsonString(source);
        JSONObject json = parseObject(source);
        isLocked = json.getBooleanValue("locked");
        batteryLevel = json.getIntValue("batteryLevel");
        return this;
    }
    @Override public String toString() {
        return "SmartLock{deviceId=" + getDeviceId() + ", name='" + getName()
                + "', manufacturer=" + getManufacturer() + ", locked=" + isLocked
                + ", batteryLevel=" + batteryLevel + "}";
    }
}

package cn.edu.nwpu.homesphere.device;

import cn.edu.nwpu.homesphere.energy.RunningLog;
import com.alibaba.fastjson2.JSONObject;

import java.util.Date;

/** 浴室体重秤，记录体重读数和电池余量。 */
public class BathroomScale extends Device {
    /** 最近一次测得体重，单位 kg。 */
    private double bodyMass;
    /** 电池余量百分比。 */
    private int batteryLevel;
    /** 创建默认体重秤。 */
    public BathroomScale() { }
    /**
     * 创建体重秤。
     * @param deviceId 设备 ID
     * @param name 设备名称
     * @param manufacturer 制造商
     */
    public BathroomScale(int deviceId, String name, Manufacturer manufacturer) {
        super(deviceId, name, manufacturer);
    }
    /** @return 最近一次体重读数，单位 kg */
    public double getBodyMass() { return bodyMass; }
    /**
     * 更新体重读数并追加日志。
     * @param bodyMass 体重，必须为有限正数
     */
    public void setBodyMass(double bodyMass) {
        if (!Double.isFinite(bodyMass) || bodyMass <= 0) throw new IllegalArgumentException("体重必须为正数");
        this.bodyMass = bodyMass;
        addRunningLog(new RunningLog(new Date(), "setBodyMass: " + bodyMass, RunningLog.Type.INFO, ""));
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
        json.put("bodyMass", bodyMass);
        json.put("batteryLevel", batteryLevel);
    }
    /** {@inheritDoc} */
    @Override public BathroomScale parseFromJsonString(String source) {
        super.parseFromJsonString(source);
        JSONObject json = parseObject(source);
        bodyMass = json.getDoubleValue("bodyMass");
        batteryLevel = json.getIntValue("batteryLevel");
        return this;
    }
    @Override public String toString() {
        return "BathroomScale{deviceId=" + getDeviceId() + ", name='" + getName()
                + "', manufacturer=" + getManufacturer() + ", bodyMass=" + bodyMass
                + ", batteryLevel=" + batteryLevel + "}";
    }
}

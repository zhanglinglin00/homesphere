package cn.edu.nwpu.homesphere.device;

import cn.edu.nwpu.homesphere.energy.EnergyReporting;
import cn.edu.nwpu.homesphere.energy.RunningLog;
import com.alibaba.fastjson2.JSONObject;

import java.util.Date;

/** 带温度设定及能耗报告能力的空调。 */
public class AirConditioner extends Device implements EnergyReporting {
    /** 当前室温，摄氏度。 */
    private double currTemp;
    /** 目标温度，摄氏度。 */
    private double targetTemp;

    /** 创建默认空调。 */
    public AirConditioner() { }
    /**
     * 创建空调。
     * @param deviceId 设备 ID
     * @param name 设备名称
     * @param manufacturer 制造商
     */
    public AirConditioner(int deviceId, String name, Manufacturer manufacturer) {
        super(deviceId, name, manufacturer);
    }
    /** @return 当前室温 */
    public double getCurrTemp() { return currTemp; }
    /** @param currTemp 当前室温 */
    public void setCurrTemp(double currTemp) { this.currTemp = currTemp; }
    /** @return 目标温度 */
    public double getTargetTemp() { return targetTemp; }
    /**
     * 设置目标温度并记录事件。
     * @param targetTemp 目标温度（16 至 32 摄氏度）
     */
    public void setTargetTemp(double targetTemp) {
        if (!Double.isFinite(targetTemp) || targetTemp < 16 || targetTemp > 32)
            throw new IllegalArgumentException("空调目标温度必须在 16 至 32 摄氏度之间");
        this.targetTemp = targetTemp;
        addRunningLog(new RunningLog(new Date(), "setTemperature: " + targetTemp, RunningLog.Type.INFO, ""));
    }
    private double nominalPower() { return Math.abs(targetTemp - currTemp) * 0.5; }
    /** @return 当前运行功率，单位 kW */
    @Override public double getPower() { return isPowerStatus() ? nominalPower() : 0; }
    /**
     * 按设备运行日志中开关机区间估算能耗。
     * @param startTime 区间起点（包含）
     * @param endTime 区间终点（不包含）
     * @return kWh
     */
    @Override public double getReport(Date startTime, Date endTime) {
        return calculateEnergy(startTime, endTime, nominalPower());
    }
    @Override protected void appendDeviceJson(JSONObject json) {
        json.put("currTemp", currTemp);
        json.put("targetTemp", targetTemp);
    }
    /** {@inheritDoc} */
    @Override public AirConditioner parseFromJsonString(String source) {
        super.parseFromJsonString(source);
        JSONObject json = parseObject(source);
        currTemp = json.getDoubleValue("currTemp");
        targetTemp = json.getDoubleValue("targetTemp");
        return this;
    }
    @Override public String toString() {
        return "AirConditioner{deviceId=" + getDeviceId() + ", name='" + getName()
                + "', manufacturer=" + getManufacturer() + ", currTemp=" + currTemp
                + ", targetTemp=" + targetTemp + "}";
    }
}

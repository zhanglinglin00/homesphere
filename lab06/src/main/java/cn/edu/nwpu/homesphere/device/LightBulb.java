package cn.edu.nwpu.homesphere.device;

import cn.edu.nwpu.homesphere.energy.EnergyReporting;
import cn.edu.nwpu.homesphere.energy.RunningLog;
import com.alibaba.fastjson2.JSONObject;

import java.util.Date;

/** 支持亮度、色温调节和能耗报告的智能灯泡。 */
public class LightBulb extends Device implements EnergyReporting {
    /** 亮度百分比，范围 0 至 100。 */
    private int brightness;
    /** 色温，单位 K，范围 2300 至 7000。 */
    private int colorTemp;
    /** 创建默认灯泡。 */
    public LightBulb() { }
    /**
     * 创建智能灯泡。
     * @param deviceId 设备 ID
     * @param name 设备名称
     * @param manufacturer 制造商
     */
    public LightBulb(int deviceId, String name, Manufacturer manufacturer) {
        super(deviceId, name, manufacturer);
    }
    /** @return 亮度百分比 */
    public int getBrightness() { return brightness; }
    /**
     * 设置亮度。
     * @param brightness 0 至 100
     */
    public void setBrightness(int brightness) {
        if (brightness < 0 || brightness > 100) throw new IllegalArgumentException("亮度必须为 0 至 100");
        this.brightness = brightness;
        addRunningLog(new RunningLog(new Date(), "setBrightness: " + brightness, RunningLog.Type.INFO, ""));
    }
    /** @return 色温 */
    public int getColorTemp() { return colorTemp; }
    /**
     * 设置灯泡色温。
     * @param colorTemp 2300 至 7000 K
     */
    public void setColorTemp(int colorTemp) {
        if (colorTemp < 2300 || colorTemp > 7000) throw new IllegalArgumentException("色温必须为 2300 至 7000 K");
        this.colorTemp = colorTemp;
        addRunningLog(new RunningLog(new Date(), "setColorTemp: " + colorTemp, RunningLog.Type.INFO, ""));
    }
    /** @return 当前功率，单位 kW */
    @Override public double getPower() { return isPowerStatus() ? brightness * 0.01 : 0; }
    /** @return 时间窗能耗，单位 kWh */
    @Override public double getReport(Date startTime, Date endTime) {
        return calculateEnergy(startTime, endTime, brightness * 0.01);
    }
    @Override protected void appendDeviceJson(JSONObject json) {
        json.put("brightness", brightness);
        json.put("colorTemp", colorTemp);
    }
    /** {@inheritDoc} */
    @Override public LightBulb parseFromJsonString(String source) {
        super.parseFromJsonString(source);
        JSONObject json = parseObject(source);
        brightness = json.getIntValue("brightness");
        colorTemp = json.getIntValue("colorTemp");
        return this;
    }
    @Override public String toString() {
        return "LightBulb{deviceId=" + getDeviceId() + ", name='" + getName()
                + "', manufacturer=" + getManufacturer() + ", brightness=" + brightness
                + ", colorTemp=" + colorTemp + "}";
    }
}

package cn.edu.nwpu.homesphere.device;

import cn.edu.nwpu.homesphere.energy.RunningLog;
import cn.edu.nwpu.homesphere.energy.EnergyReporting;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;

import java.text.ParseException;
import java.text.ParsePosition;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * 智能家居设备的抽象基类，维护标识、制造商、供电状态与运行日志。
 *
 * <p>JSON 表示只包含制造商的标量信息，不包含制造商所持设备集合，因而避免
 * 制造商—设备关系造成的递归序列化。</p>
 */
public abstract class Device {
    /** 设备唯一标识符。 */
    private int deviceId;
    /** 设备显示名称。 */
    private String name;
    /** 设备在线状态。 */
    private boolean isOnline;
    /** 当前电源状态。 */
    private boolean powerStatus;
    /** 关联制造商。 */
    private Manufacturer manufacturer;
    /** 按发生顺序保存的设备运行日志。 */
    private List<RunningLog> runningLogs = new ArrayList<>();

    /** 创建默认状态的设备，供兼容及反序列化使用。 */
    public Device() { }

    /**
     * 创建具备标识、名称和制造商关联的在线设备。
     *
     * @param deviceId 设备 ID
     * @param name 设备名称
     * @param manufacturer 制造商
     */
    public Device(int deviceId, String name, Manufacturer manufacturer) {
        this.deviceId = deviceId;
        this.name = name;
        this.manufacturer = manufacturer;
        this.isOnline = true;
    }

    /** @return 设备 ID */
    public int getDeviceId() { return deviceId; }
    /** @param deviceId 设备 ID */
    public void setDeviceId(int deviceId) { this.deviceId = deviceId; }
    /** @return 设备名称 */
    public String getName() { return name; }
    /** @param name 设备名称 */
    public void setName(String name) { this.name = name; }
    /** @return 设备是否在线 */
    public boolean isOnline() { return isOnline; }
    /** @param online 在线状态 */
    public void setOnline(boolean online) { isOnline = online; }
    /** @return 当前是否通电 */
    public boolean isPowerStatus() { return powerStatus; }
    /** @param powerStatus 电源状态 */
    public void setPowerStatus(boolean powerStatus) { this.powerStatus = powerStatus; }
    /** @return 关联制造商，可能为空 */
    public Manufacturer getManufacturer() { return manufacturer; }
    /** @param manufacturer 新的制造商关联 */
    public void setManufacturer(Manufacturer manufacturer) { this.manufacturer = manufacturer; }

    /**
     * 记录开机事件并更新电源状态。
     *
     * <p>重复开机仍会记录调用事件，以保持既有交互语义。</p>
     */
    public void powerOn() {
        powerStatus = true;
        addRunningLog(new RunningLog(new Date(), "powerOn", RunningLog.Type.INFO, ""));
    }

    /** 记录关机事件并更新电源状态。 */
    public void powerOff() {
        powerStatus = false;
        addRunningLog(new RunningLog(new Date(), "powerOff", RunningLog.Type.INFO, ""));
    }

    /**
     * 追加运行日志。
     *
     * @param runningLog 待追加日志
     */
    public void addRunningLog(RunningLog runningLog) {
        runningLogs.add(Objects.requireNonNull(runningLog, "运行日志不能为空"));
    }

    /** @return 设备日志列表（保持 lab02 的可修改列表 API） */
    public List<RunningLog> getRunningLog() { return runningLogs; }

    /** 在标准输出中显示全部运行日志。 */
    public void displayRunningLog() {
        for (RunningLog log : runningLogs) System.out.println(log);
    }

    /**
     * 计算指定时间窗中设备通电时长对应的能耗。
     *
     * <p>时间窗采用左闭右开区间 [start,end)：边界时刻的开机状态适用于随后
     * 的时间段。若 end 晚于当前时刻，只计至当前时刻；start/end 为空或反序时
     * 返回 0。设备在 start 前无日志而当前处于通电状态时，按整个请求区间通电
     * 处理。powerKw 表示本次报告使用的固定功率模型，单位为 kW。</p>
     *
     * @param start 开始时间（包含）
     * @param end 结束时间（不包含）
     * @param powerKw 通电期间功率，单位 kW
     * @return 能耗，单位 kWh
     */
    protected double calculateEnergy(Date start, Date end, double powerKw) {
        if (start == null || end == null || !end.after(start) || powerKw <= 0
                || !Double.isFinite(powerKw)) return 0.0;
        long begin = start.getTime();
        long finish = Math.min(end.getTime(), System.currentTimeMillis());
        if (finish <= begin) return 0.0;

        List<RunningLog> logs = new ArrayList<>(runningLogs);
        logs.sort((left, right) -> {
            Date a = left.getDateTime();
            Date b = right.getDateTime();
            if (a == null) return b == null ? 0 : -1;
            if (b == null) return 1;
            return a.compareTo(b);
        });

        boolean on = false;
        boolean hasPriorPowerEvent = false;
        for (RunningLog log : logs) {
            if (log.getDateTime() == null || log.getDateTime().getTime() > begin) continue;
            if ("powerOn".equals(log.getEvent())) {
                on = true;
                hasPriorPowerEvent = true;
            } else if ("powerOff".equals(log.getEvent())) {
                on = false;
                hasPriorPowerEvent = true;
            }
        }
        if (!hasPriorPowerEvent && powerStatus) on = true;

        long cursor = begin;
        double poweredMillis = 0.0;
        for (RunningLog log : logs) {
            if (log.getDateTime() == null) continue;
            long time = log.getDateTime().getTime();
            if (time <= begin || time > finish) continue;
            if (on) poweredMillis += time - cursor;
            cursor = time;
            if ("powerOn".equals(log.getEvent())) on = true;
            else if ("powerOff".equals(log.getEvent())) on = false;
        }
        if (on) poweredMillis += finish - cursor;
        return powerKw * poweredMillis / 3_600_000.0;
    }

    /**
     * 将设备属性编码为 JSON 字符串。制造商只写入 id/name/protocols 标量信息，
     * 运行日志时间使用 {@code yyyy-MM-dd HH:mm:ss} 格式。
     *
     * @return 当前设备的 JSON 表示
     */
    public String formatToJsonString() {
        JSONObject json = new JSONObject();
        json.put("deviceId", deviceId);
        json.put("name", name);
        json.put("online", isOnline);
        json.put("powerStatus", powerStatus);
        if (this instanceof EnergyReporting energyReporting) {
            json.put("power", energyReporting.getPower());
        }
        if (manufacturer != null) {
            JSONObject maker = new JSONObject();
            maker.put("manufacturerId", manufacturer.getManufacturerId());
            maker.put("name", manufacturer.getName());
            maker.put("protocols", manufacturer.getProtocols());
            json.put("manufacturer", maker);
        }
        JSONArray logs = new JSONArray();
        for (RunningLog log : runningLogs) {
            JSONObject entry = new JSONObject();
            entry.put("dateTime", formatLogDate(log.getDateTime()));
            entry.put("event", log.getEvent());
            entry.put("note", log.getNote());
            entry.put("type", log.getType() == null ? null : log.getType().name());
            logs.add(entry);
        }
        json.put("runningLog", logs);
        appendDeviceJson(json);
        return JSON.toJSONString(json);
    }

    /**
     * 将具体设备类型独有的属性追加到 JSON 对象。
     *
     * @param json 正在构造的设备 JSON 对象
     */
    protected void appendDeviceJson(JSONObject json) { }

    /**
     * 从 JSON 更新设备通用属性；具体子类同时恢复其专属属性，并返回当前对象，
     * 以支持链式调用。
     *
     * @param source 设备 JSON 字符串
     * @return 完成属性恢复的当前设备实例
     * @throws IllegalArgumentException JSON 为空、格式错误或根节点不是对象时
     */
    public Device parseFromJsonString(String source) {
        JSONObject json = parseObject(source);
        deviceId = json.getIntValue("deviceId");
        name = json.getString("name");
        isOnline = json.containsKey("online")
                ? json.getBooleanValue("online") : json.getBooleanValue("isOnline");
        powerStatus = json.getBooleanValue("powerStatus");
        JSONObject maker = json.getJSONObject("manufacturer");
        manufacturer = maker == null ? null : new Manufacturer(
                maker.getIntValue("manufacturerId"), maker.getString("name"), maker.getString("protocols"));
        JSONArray logs = json.getJSONArray("runningLog");
        if (logs == null) {
            logs = json.getJSONArray("runningLogs");
        }
        runningLogs = parseRunningLogs(logs);
        return this;
    }

    private static String formatLogDate(Date dateTime) {
        return dateTime == null ? "" : new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(dateTime);
    }

    private static List<RunningLog> parseRunningLogs(JSONArray logs) {
        List<RunningLog> parsedLogs = new ArrayList<>();
        if (logs == null) {
            return parsedLogs;
        }
        for (int index = 0; index < logs.size(); index++) {
            JSONObject entry = logs.getJSONObject(index);
            if (entry == null) {
                throw new IllegalArgumentException("运行日志数组中的元素必须是 JSON 对象");
            }
            String typeName = entry.getString("type");
            RunningLog.Type type = typeName == null || typeName.isBlank()
                    ? null : RunningLog.Type.valueOf(typeName);
            parsedLogs.add(new RunningLog(parseLogDate(entry.get("dateTime")),
                    entry.getString("event"), type, entry.getString("note")));
        }
        return parsedLogs;
    }

    private static Date parseLogDate(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Date date) {
            return new Date(date.getTime());
        }
        if (value instanceof Number number) {
            return new Date(number.longValue());
        }
        if (value instanceof String text) {
            if (text.isBlank()) {
                return null;
            }
            SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            format.setLenient(false);
            ParsePosition position = new ParsePosition(0);
            Date parsedDate = format.parse(text, position);
            if (parsedDate == null || position.getIndex() != text.length()) {
                ParseException cause = new ParseException(
                        "运行日志时间格式错误，应为 yyyy-MM-dd HH:mm:ss", position.getErrorIndex());
                throw new IllegalArgumentException(cause.getMessage(), cause);
            }
            return parsedDate;
        }
        throw new IllegalArgumentException("运行日志时间必须为字符串或时间戳");
    }

    /**
     * 将输入 JSON 解析为对象，并拒绝空或无效根节点。
     *
     * @param source 待解析的 JSON 字符串
     * @return 解析后的 JSON 对象
     * @throws IllegalArgumentException JSON 为空、格式错误或根节点不是对象
     */
    protected static JSONObject parseObject(String source) {
        JSONObject json = JSON.parseObject(source);
        if (json == null) throw new IllegalArgumentException("设备 JSON 不能为空");
        return json;
    }

    /** 设备按具体类型及 ID 判断相等，避免不同产品因 ID 相同误判。 */
    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        return deviceId == ((Device) obj).deviceId;
    }

    /** @return 设备 ID 的散列值 */
    @Override
    public int hashCode() {
        return Integer.hashCode(deviceId);
    }

    /** @return 包含设备主要状态的简洁描述 */
    @Override
    public String toString() {
        return getClass().getSimpleName() + "{deviceId=" + deviceId + ", name='" + name
                + "', isOnline=" + isOnline + ", powerStatus=" + powerStatus + "}";
    }
}

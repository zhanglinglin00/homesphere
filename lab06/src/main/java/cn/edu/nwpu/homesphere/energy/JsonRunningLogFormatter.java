package cn.edu.nwpu.homesphere.energy;

import cn.edu.nwpu.homesphere.device.Device;
import cn.edu.nwpu.homesphere.household.Household;
import cn.edu.nwpu.homesphere.household.Room;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;

/**
 * 使用 fastjson2 输出完整层级运行日志的 JSON 策略。
 *
 * <p>通过显式构建输出对象规避制造商和设备之间的反向引用，不会泄露设备对象图。</p>
 */
public final class JsonRunningLogFormatter implements RunningLogFormatter {
    /** {@inheritDoc} */
    @Override public String format(Household household) {
        FormatterSupport.requireHousehold(household);
        JSONObject root = new JSONObject();
        root.put("householdId", household.getHouseholdId());
        root.put("address", FormatterSupport.text(household.getAddress()));
        JSONArray rooms = new JSONArray();
        for (Room room : household.getRooms()) {
            JSONObject roomJson = new JSONObject();
            roomJson.put("roomId", room.getRoomId());
            roomJson.put("roomName", FormatterSupport.text(room.getName()));
            JSONArray devices = new JSONArray();
            for (Device device : room.getDevices()) {
                JSONObject deviceJson = new JSONObject();
                deviceJson.put("deviceId", device.getDeviceId());
                deviceJson.put("deviceName", FormatterSupport.text(device.getName()));
                JSONArray logs = new JSONArray();
                for (RunningLog log : device.getRunningLog()) {
                    JSONObject logJson = new JSONObject();
                    logJson.put("dateTime", FormatterSupport.date(log.getDateTime()));
                    logJson.put("event", FormatterSupport.text(log.getEvent()));
                    logJson.put("type", log.getType() == null ? "" : log.getType().name());
                    logJson.put("note", FormatterSupport.text(log.getNote()));
                    logs.add(logJson);
                }
                deviceJson.put("runningLogs", logs);
                devices.add(deviceJson);
            }
            roomJson.put("devices", devices);
            rooms.add(roomJson);
        }
        root.put("rooms", rooms);
        return JSON.toJSONString(root);
    }
}

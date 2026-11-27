package cn.edu.nwpu.homesphere.energy;

import cn.edu.nwpu.homesphere.device.Device;
import cn.edu.nwpu.homesphere.household.Household;
import cn.edu.nwpu.homesphere.household.Room;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** 格式化策略共享的日期与空值处理工具。 */
final class FormatterSupport {
    private FormatterSupport() { }
    static String text(String value) { return value == null ? "" : value; }
    static String date(Date value) {
        return value == null ? "" : new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ROOT).format(value);
    }
    static void requireHousehold(Household household) {
        if (household == null) throw new IllegalArgumentException("家庭对象不能为空");
    }
    static Iterable<Room> rooms(Household household) { return household.getRooms(); }
    static Iterable<Device> devices(Room room) { return room.getDevices(); }
}

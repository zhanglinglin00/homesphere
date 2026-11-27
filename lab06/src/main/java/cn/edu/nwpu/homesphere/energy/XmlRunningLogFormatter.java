package cn.edu.nwpu.homesphere.energy;

import cn.edu.nwpu.homesphere.device.Device;
import cn.edu.nwpu.homesphere.household.Household;
import cn.edu.nwpu.homesphere.household.Room;
import org.dom4j.Document;
import org.dom4j.DocumentHelper;
import org.dom4j.Element;
import org.dom4j.io.OutputFormat;
import org.dom4j.io.XMLWriter;

import java.io.IOException;
import java.io.StringWriter;

/**
 * 使用 dom4j 构造 XML 的运行日志策略。
 *
 * <p>XML 节点和属性均通过 dom4j API 创建，动态属性值由 XMLWriter 进行 XML
 * 转义，避免使用字符串拼接破坏文档结构。</p>
 */
public final class XmlRunningLogFormatter implements RunningLogFormatter {
    /**
     * 将家庭、房间、设备及完整运行日志层次序列化为格式化 XML。
     *
     * @param household 待导出的家庭
     * @return UTF-8 XML 文档，包含 XML 声明
     * @throws IllegalArgumentException 家庭参数为空
     * @throws IllegalStateException XML 文档构造或序列化失败
     */
    @Override
    public String format(Household household) {
        FormatterSupport.requireHousehold(household);
        try {
            Document document = DocumentHelper.createDocument();
            Element root = document.addElement("household")
                    .addAttribute("householdId", Integer.toString(household.getHouseholdId()))
                    .addAttribute("address", FormatterSupport.text(household.getAddress()));
            Element rooms = root.addElement("rooms");
            for (Room room : household.getRooms()) {
                Element roomElement = rooms.addElement("room")
                        .addAttribute("roomId", Integer.toString(room.getRoomId()))
                        .addAttribute("roomName", FormatterSupport.text(room.getName()));
                Element devices = roomElement.addElement("devices");
                for (Device device : room.getDevices()) {
                    Element deviceElement = devices.addElement("device")
                            .addAttribute("deviceId", Integer.toString(device.getDeviceId()))
                            .addAttribute("deviceName", FormatterSupport.text(device.getName()));
                    Element logs = deviceElement.addElement("runningLogs");
                    for (RunningLog log : device.getRunningLog()) {
                        logs.addElement("runningLog")
                                .addAttribute("dateTime", FormatterSupport.date(log.getDateTime()))
                                .addAttribute("event", FormatterSupport.text(log.getEvent()))
                                .addAttribute("type", log.getType() == null ? "" : log.getType().name())
                                .addAttribute("note", FormatterSupport.text(log.getNote()));
                    }
                }
            }
            OutputFormat format = OutputFormat.createPrettyPrint();
            format.setEncoding("UTF-8");
            StringWriter writer = new StringWriter();
            XMLWriter xmlWriter = new XMLWriter(writer, format);
            xmlWriter.write(document);
            xmlWriter.flush();
            return writer.toString();
        } catch (IOException exception) {
            throw new IllegalStateException("无法格式化运行日志为 XML", exception);
        }
    }
}

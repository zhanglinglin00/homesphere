package cn.edu.nwpu.homesphere.energy;

import cn.edu.nwpu.homesphere.device.Device;
import cn.edu.nwpu.homesphere.household.Household;
import cn.edu.nwpu.homesphere.household.Room;

/**
 * 以 UTF-8 HTML 页面格式输出运行日志的策略。
 *
 * <p>所有来自家庭、房间、设备及日志的数据均经过 HTML 文本节点转义，包含
 * 引号转义以便同一方法也可安全用于属性上下文。</p>
 */
public final class HtmlRunningLogFormatter implements RunningLogFormatter {
    /** {@inheritDoc} */
    @Override public String format(Household household) {
        FormatterSupport.requireHousehold(household);
        StringBuilder html = new StringBuilder(512);
        html.append("<!doctype html><html><head><meta charset=\"UTF-8\"><title>")
                .append(escape("HomeSphere 运行日志"))
                .append("</title></head><body><h1>智能家居生态系统 HomeSphere v3.0</h1><p>householdId: ")
                .append(household.getHouseholdId()).append(", address: ")
                .append(escape(FormatterSupport.text(household.getAddress()))).append("</p>");
        for (Room room : household.getRooms()) {
            html.append("<section><h2>roomId: ").append(room.getRoomId()).append(", roomName: ")
                    .append(escape(FormatterSupport.text(room.getName())))
                    .append("</h2><table><thead><tr><th>deviceId</th><th>deviceName</th><th>runningLogs</th>")
                    .append("</tr></thead><tbody>");
            for (Device device : room.getDevices()) {
                html.append("<tr><td>").append(device.getDeviceId()).append("</td><td>")
                        .append(escape(FormatterSupport.text(device.getName()))).append("</td><td><ul>");
                for (RunningLog log : device.getRunningLog()) {
                    html.append("<li>").append(escape(FormatterSupport.date(log.getDateTime())))
                            .append(", ").append(escape(FormatterSupport.text(log.getEvent())))
                            .append(", ").append(escape(log.getType() == null ? "" : log.getType().name()))
                            .append(", ").append(escape(FormatterSupport.text(log.getNote()))).append("</li>");
                }
                html.append("</ul></td></tr>");
            }
            html.append("</tbody></table></section>");
        }
        return html.append("</body></html>").toString();
    }

    /** 将动态内容转义为安全的 HTML 文本/属性片段。 */
    private static String escape(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }
}

package cn.edu.nwpu.homesphere.energy;

import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * 一条设备运行记录，包含时间、事件、等级和补充说明。
 *
 * <p>日志对象不负责格式化整个家庭的数据；多格式输出由独立策略负责。</p>
 */
public class RunningLog {
    /** 事件发生时刻。 */
    private Date dateTime;
    /** 操作或状态变化事件名。 */
    private String event;
    /** 日志严重级别。 */
    private Type type;
    /** 可选补充说明。 */
    private String note;

    /** 运行日志级别。 */
    public enum Type {
        /** 普通信息。 */
        INFO,
        /** 需要关注的情况。 */
        WARNING,
        /** 错误情况。 */
        ERROR
    }

    /** 创建可供反序列化使用的空日志。 */
    public RunningLog() { }

    /**
     * 创建完整运行日志记录。
     *
     * @param dateTime 发生时间
     * @param event 事件描述
     * @param type 日志级别
     * @param note 附加说明
     */
    public RunningLog(Date dateTime, String event, Type type, String note) {
        this.dateTime = dateTime;
        this.event = event;
        this.type = type;
        this.note = note;
    }
    /** @return 发生时间 */
    public Date getDateTime() { return dateTime; }
    /** @param dateTime 发生时间 */
    public void setDateTime(Date dateTime) { this.dateTime = dateTime; }
    /** @return 事件描述 */
    public String getEvent() { return event; }
    /** @param event 事件描述 */
    public void setEvent(String event) { this.event = event; }
    /** @return 日志级别 */
    public Type getType() { return type; }
    /** @param type 日志级别 */
    public void setType(Type type) { this.type = type; }
    /** @return 附加说明 */
    public String getNote() { return note; }
    /** @param note 附加说明 */
    public void setNote(String note) { this.note = note; }

    /** @return 面向调试输出的完整时间日志描述 */
    @Override public String toString() {
        String formatted = dateTime == null ? "" : new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(dateTime);
        return "RunningLog{dateTime=" + formatted + ", event='" + event + "', type="
                + (type == null ? "" : type.name()) + ", note='" + note + "'}";
    }
}

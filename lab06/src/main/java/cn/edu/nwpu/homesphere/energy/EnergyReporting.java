package cn.edu.nwpu.homesphere.energy;

import java.util.Date;

/**
 * 设备能耗查询契约。
 *
 * <p>功率以千瓦（kW）表示，能耗报告以千瓦时（kWh）表示；报告时间窗采用
 * [start,end) 左闭右开语义，反序或空边界由实现返回零。</p>
 */
public interface EnergyReporting {
    /**
     * 获取设备当前瞬时功率。
     * @return 当前功率，单位 kW
     */
    double getPower();

    /**
     * 获取给定时间窗的能耗。
     * @param startTime 区间起点（包含）
     * @param endTime 区间终点（不包含）
     * @return 耗电量，单位 kWh
     */
    double getReport(Date startTime, Date endTime);
}

package cn.edu.nwpu.homesphere.energy;

import cn.edu.nwpu.homesphere.household.Household;

/**
 * 家庭运行日志格式化策略接口。
 *
 * <p>具体策略负责以某种可替换表示完整输出家庭、房间、设备及日志信息。</p>
 */
public interface RunningLogFormatter {
    /**
     * 格式化给定家庭的全部运行日志。
     *
     * @param household 待输出的家庭
     * @return 按实现格式编码的完整文档
     */
    String format(Household household);
}

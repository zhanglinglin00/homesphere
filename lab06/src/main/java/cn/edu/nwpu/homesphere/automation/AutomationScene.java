package cn.edu.nwpu.homesphere.automation;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 一组按序执行的设备操作，代表一个可手动触发的家庭自动化场景。
 */
public class AutomationScene {
    /** 场景唯一标识。 */
    private int sceneId;
    /** 场景名称。 */
    private String name;
    /** 场景说明。 */
    private String description;
    /** 场景动作，按添加顺序执行。 */
    private final List<DeviceAction> actions = new ArrayList<>();

    /** 创建空场景。 */
    public AutomationScene() { }
    /**
     * 创建场景。
     * @param sceneId 场景 ID
     * @param name 场景名称
     * @param description 场景描述
     */
    public AutomationScene(int sceneId, String name, String description) {
        this.sceneId = sceneId;
        this.name = name;
        this.description = description;
    }
    /** @return 场景 ID */
    public int getSceneId() { return sceneId; }
    /** @param sceneId 场景 ID */
    public void setSceneId(int sceneId) { this.sceneId = sceneId; }
    /** @return 场景名称 */
    public String getName() { return name; }
    /** @param name 场景名称 */
    public void setName(String name) { this.name = name; }
    /** @return 场景描述 */
    public String getDescription() { return description; }
    /** @param description 场景描述 */
    public void setDescription(String description) { this.description = description; }

    /**
     * 将非空动作追加到场景。
     * @param action 待追加动作
     */
    public void addAction(DeviceAction action) {
        actions.add(Objects.requireNonNull(action, "场景动作不能为空"));
    }
    /**
     * 移除指定动作。
     * @param action 目标动作
     */
    public void removeAction(DeviceAction action) { actions.remove(action); }
    /** @return 场景内动作列表（lab02 兼容 API，保持可修改） */
    public List<DeviceAction> getActions() { return actions; }

    /** 按配置顺序执行所有设备动作。 */
    public void manualTrig() {
        for (DeviceAction action : actions) action.execute();
    }

    /** @return 场景信息和动作描述 */
    @Override public String toString() {
        return "AutomationScene{sceneId=" + sceneId + ", name='" + name
                + "', description='" + description + "', actions=" + actions + "}";
    }
}

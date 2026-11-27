package cn.edu.nwpu.homesphere.lab06.agent;

import cn.edu.nwpu.homesphere.automation.AutomationScene;
import cn.edu.nwpu.homesphere.device.Device;
import cn.edu.nwpu.homesphere.household.Household;
import cn.edu.nwpu.homesphere.household.Room;
import cn.edu.nwpu.homesphere.lab06.application.HomeSphereService;
import cn.edu.nwpu.homesphere.lab06.simulator.DeviceSimulator;
import cn.edu.nwpu.homesphere.lab06.simulator.SceneExecutionResult;
import cn.edu.nwpu.homesphere.lab06.simulator.SceneExecutionResult.Status;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

public class AgentCommandTools {
    private static final Set<String> ALLOWED_COMMANDS = Set.of(
            "powerOn", "powerOff", "setTemperature", "setBrightness", "setColorTemperature", "setLocked");

    private final int userId;
    private final int householdId;
    private final HomeSphereService homeSphereService;
    private final DeviceSimulator simulator;
    private final int maxActions;
    private final AtomicInteger used = new AtomicInteger();

    AgentCommandTools(int userId, int householdId, HomeSphereService homeSphereService,
                      DeviceSimulator simulator, int maxActions) {
        this.userId = userId;
        this.householdId = householdId;
        this.homeSphereService = homeSphereService;
        this.simulator = simulator;
        this.maxActions = maxActions;
    }

    @Tool(description = "在当前授权家庭的指定设备上执行一条经过校验的安全操作")
    public String executeDeviceCommand(
            @ToolParam(description = "设备目录中的整数设备 ID") int deviceId,
            @ToolParam(description = "安全命令名称") String command,
            @ToolParam(description = "命令参数") String parameter) {
        if (used.get() >= maxActions) {
            return "FAIL: 本次请求操作次数已达上限 " + maxActions;
        }
        Device device = simulator.device(deviceId);
        if (device == null) {
            return "FAIL: 设备不存在";
        }
        Household owner = findHousehold(device);
        if (owner == null || owner.getHouseholdId() != householdId) {
            return "FAIL: 设备不属于当前授权家庭";
        }
        if (command == null || !ALLOWED_COMMANDS.contains(command)) {
            return "FAIL: 命令不被允许：" + command;
        }
        Map<String, Object> params;
        try {
            params = buildParams(command, parameter);
        } catch (RuntimeException e) {
            return "FAIL: 参数无效：" + e.getMessage();
        }
        try {
            simulator.command(deviceId, command, params);
            used.incrementAndGet();
            return "OK: " + device.getName() + " 已执行 " + command;
        } catch (RuntimeException e) {
            return "FAIL: " + e.getMessage();
        }
    }

    @Tool(description = "执行当前授权家庭中名称匹配的预定义场景")
    public String executeScene(
            @ToolParam(description = "预定义场景的完整名称") String sceneName) {
        if (used.get() >= maxActions) {
            return "FAIL: 本次请求操作次数已达上限 " + maxActions;
        }
        AutomationScene target = null;
        for (AutomationScene scene : simulator.scenes(householdId)) {
            if (scene.getName() != null && scene.getName().equals(sceneName)) {
                target = scene;
                break;
            }
        }
        if (target == null) {
            return "FAIL: 当前家庭没有这个场景：" + sceneName;
        }
        SceneExecutionResult result = simulator.runScene(householdId, target.getSceneId());
        used.incrementAndGet();
        long ok = result.actions().stream().filter(a -> a.status() == Status.SUCCEEDED).count();
        if (result.successful()) {
            return "OK: 场景「" + target.getName() + "」执行成功，共 " + result.actions().size() + " 项动作";
        }
        return "FAIL: 场景「" + target.getName() + "」部分失败，成功 " + ok + "/" + result.actions().size();
    }

    private Map<String, Object> buildParams(String command, String parameter) {
        String value = parameter == null ? "" : parameter.trim();
        return switch (command) {
            case "powerOn", "powerOff" -> Map.of();
            case "setTemperature" -> Map.of("temperature", Double.parseDouble(value));
            case "setBrightness" -> Map.of("brightness", Integer.parseInt(value));
            case "setColorTemperature" -> Map.of("colorTemperature", Integer.parseInt(value));
            case "setLocked" -> Map.of("locked", Boolean.parseBoolean(value));
            default -> throw new IllegalArgumentException("不支持的命令");
        };
    }

    private Household findHousehold(Device device) {
        for (Household household : simulator.households()) {
            Room room = simulator.room(household.getHouseholdId(), device.getDeviceId());
            if (room != null) {
                return household;
            }
        }
        return null;
    }
}

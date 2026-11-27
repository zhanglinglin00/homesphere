package cn.edu.nwpu.homesphere.lab06.simulator;

import cn.edu.nwpu.homesphere.automation.AutomationScene;
import cn.edu.nwpu.homesphere.automation.DeviceAction;
import cn.edu.nwpu.homesphere.device.Device;
import cn.edu.nwpu.homesphere.household.Household;
import cn.edu.nwpu.homesphere.household.Room;
import cn.edu.nwpu.homesphere.io.HouseholdDataLoader;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

@Component
public class SimulatorStore implements DeviceSimulator {
    private final Household household;

    public SimulatorStore() {
        this.household = loadSampleData();
    }

    private static Household loadSampleData() {
        try (InputStream data = SimulatorStore.class.getResourceAsStream("/household.dat")) {
            if (data == null) {
                throw new IllegalStateException("lab05 的 household.dat 样例资源不存在");
            }
            return new HouseholdDataLoader().load(new InputStreamReader(data, StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new IllegalStateException("读取 household.dat 失败", e);
        }
    }

    @Override
    public List<Household> households() {
        return List.of(household);
    }

    @Override
    public Household household(int id) {
        return household.getHouseholdId() == id ? household : null;
    }

    @Override
    public List<Device> devices(int householdId) {
        Household selected = requireHousehold(householdId);
        return selected.listAllDevices().stream()
                .sorted(Comparator.comparingInt(Device::getDeviceId))
                .toList();
    }

    @Override
    public Device device(int id) {
        return household.listAllDevices().stream()
                .filter(device -> device.getDeviceId() == id)
                .findFirst()
                .orElse(null);
    }

    @Override
    public Room room(int householdId, int deviceId) {
        Household selected = requireHousehold(householdId);
        return selected.getRooms().stream()
                .filter(room -> room.getDeviceById(deviceId) != null)
                .findFirst()
                .orElse(null);
    }

    @Override
    public List<AutomationScene> scenes(int householdId) {
        return List.copyOf(requireHousehold(householdId).getAutoScenes());
    }

    @Override
    public synchronized Device command(int deviceId, String command, Map<String, Object> parameters) {
        Device device = requireDevice(deviceId);
        if (!device.isOnline()) {
            throw new SimulatorException(503, "设备离线");
        }
        Map<String, Object> safeParameters = parameters == null ? Map.of() : parameters;
        String domainCommand = normalizeCommand(command, safeParameters);
        String domainParameter = parameterText(command, safeParameters);
        executeDomainAction(domainCommand, domainParameter, device);
        return device;
    }

    @Override
    public synchronized SceneExecutionResult runScene(int householdId, int sceneId) {
        AutomationScene scene = requireHousehold(householdId).getAutoScenes().stream()
                .filter(candidate -> candidate.getSceneId() == sceneId)
                .findFirst()
                .orElseThrow(() -> new SimulatorException(404, "场景不存在"));

        List<DeviceAction> actions = scene.getActions();
        java.util.ArrayList<SceneExecutionResult.ActionResult> results = new java.util.ArrayList<>();
        boolean failed = false;
        for (int index = 0; index < actions.size(); index++) {
            DeviceAction action = actions.get(index);
            int deviceId = action.getDevice() == null ? 0 : action.getDevice().getDeviceId();
            if (failed) {
                results.add(new SceneExecutionResult.ActionResult(index, deviceId, action.getCommand(),
                        SceneExecutionResult.Status.NOT_RUN, "前序动作失败，未执行"));
                continue;
            }
            try {
                if (action.getDevice() == null || device(action.getDevice().getDeviceId()) != action.getDevice()) {
                    throw new IllegalStateException("场景动作引用的设备不属于当前家庭");
                }
                if (!action.getDevice().isOnline()) {
                    throw new IllegalStateException("设备离线");
                }
                executeSceneAction(action);
                results.add(new SceneExecutionResult.ActionResult(index, deviceId, action.getCommand(),
                        SceneExecutionResult.Status.SUCCEEDED, "执行成功"));
            } catch (RuntimeException exception) {
                failed = true;
                results.add(new SceneExecutionResult.ActionResult(index, deviceId, action.getCommand(),
                        SceneExecutionResult.Status.FAILED, exception.getMessage()));
            }
        }
        return new SceneExecutionResult(scene.getSceneId(), scene.getName(), !failed, results);
    }

    private void executeSceneAction(DeviceAction action) {
        String command = action.getCommand();
        String parameters = action.getParameters() == null ? "" : action.getParameters().trim();
        Map<String, Object> arguments = switch (command == null ? "" : command) {
            case "powerOn", "powerOff" -> Map.of();
            case "setTemperature" -> Map.of("temperature", parseSceneNumber(parameters));
            case "setBrightness" -> Map.of("brightness", parseSceneInteger(parameters));
            case "setColorTemp" -> Map.of("colorTemperature", parseSceneInteger(parameters));
            case "setLocked" -> Map.of("locked", parseSceneBoolean(parameters));
            default -> throw new SimulatorException(400, "场景包含不支持的设备操作");
        };
        String domainCommand = normalizeCommand(
                "setColorTemp".equals(command) ? "setColorTemperature" : command, arguments);
        String domainParameter = parameterText(
                "setColorTemp".equals(command) ? "setColorTemperature" : command, arguments);
        executeDomainAction(domainCommand, domainParameter, action.getDevice());
    }

    private static double parseSceneNumber(String value) {
        try {
            double number = Double.parseDouble(value);
            if (!Double.isFinite(number)) {
                throw new NumberFormatException();
            }
            return number;
        } catch (NumberFormatException exception) {
            throw new SimulatorException(400, "场景动作参数不是有效数字");
        }
    }

    private static int parseSceneInteger(String value) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException exception) {
            throw new SimulatorException(400, "场景动作参数必须是整数");
        }
    }

    private static boolean parseSceneBoolean(String value) {
        if ("true".equalsIgnoreCase(value)) {
            return true;
        }
        if ("false".equalsIgnoreCase(value)) {
            return false;
        }
        throw new SimulatorException(400, "场景锁定参数必须为 true 或 false");
    }

    private static void executeDomainAction(String command, String parameter, Device device) {
        try {
            new DeviceAction(command, parameter, device).execute();
        } catch (IllegalArgumentException | IllegalStateException exception) {
            throw new SimulatorException(400, exception.getMessage());
        }
    }

    private Household requireHousehold(int householdId) {
        Household selected = household(householdId);
        if (selected == null) {
            throw new SimulatorException(404, "家庭不存在");
        }
        return selected;
    }

    private Device requireDevice(int deviceId) {
        Device device = device(deviceId);
        if (device == null) {
            throw new SimulatorException(404, "设备不存在");
        }
        return device;
    }

    private static String normalizeCommand(String command, Map<String, Object> parameters) {
        if (command == null || command.isBlank()) {
            throw new SimulatorException(400, "操作名称不能为空");
        }
        return switch (command) {
            case "powerOn", "powerOff" -> {
                requireNoParameters(parameters);
                yield command;
            }
            case "setTemperature" -> {
                onlyParameter(parameters, "temperature");
                double value = decimal(parameters.get("temperature"), "温度");
                range(value, 16, 30, "温度范围为 16–30°C");
                yield command;
            }
            case "setBrightness" -> {
                onlyParameter(parameters, "brightness");
                int value = integer(parameters.get("brightness"), "亮度");
                range(value, 0, 100, "亮度范围为 0–100");
                yield command;
            }
            case "setColorTemperature" -> {
                onlyParameter(parameters, "colorTemperature");
                int value = integer(parameters.get("colorTemperature"), "色温");
                range(value, 2700, 6500, "色温范围为 2700–6500K");
                yield "setColorTemp";
            }
            case "setLocked" -> {
                onlyParameter(parameters, "locked");
                if (!(parameters.get("locked") instanceof Boolean locked)) {
                    throw new SimulatorException(400, "锁定状态参数必须是布尔值");
                }
                if (!locked) {
                    throw new SimulatorException(403, "模拟器仅允许上锁，解锁默认拒绝");
                }
                yield command;
            }
            default -> throw new SimulatorException(400, "不支持的设备操作");
        };
    }

    private static String parameterText(String command, Map<String, Object> parameters) {
        return switch (command) {
            case "setTemperature", "setBrightness", "setColorTemperature" ->
                    String.valueOf(parameters.get(switch (command) {
                        case "setTemperature" -> "temperature";
                        case "setBrightness" -> "brightness";
                        default -> "colorTemperature";
                    }));
            case "setLocked" -> "true";
            default -> "";
        };
    }

    private static void requireNoParameters(Map<String, Object> parameters) {
        if (!parameters.isEmpty()) {
            throw new SimulatorException(400, "该操作不接受参数");
        }
    }

    private static void onlyParameter(Map<String, Object> parameters, String key) {
        if (parameters.size() != 1 || !parameters.containsKey(key)) {
            throw new SimulatorException(400, "操作参数无效");
        }
    }

    private static double decimal(Object value, String label) {
        if (!(value instanceof Number number) || !Double.isFinite(number.doubleValue())) {
            throw new SimulatorException(400, label + "必须是有效数字");
        }
        return number.doubleValue();
    }

    private static int integer(Object value, String label) {
        double numericValue = decimal(value, label);
        if (numericValue != Math.rint(numericValue)
                || numericValue < Integer.MIN_VALUE || numericValue > Integer.MAX_VALUE) {
            throw new SimulatorException(400, label + "必须是整数");
        }
        return (int) numericValue;
    }

    private static void range(double value, double minimum, double maximum, String message) {
        if (value < minimum || value > maximum) {
            throw new SimulatorException(400, message);
        }
    }

    public static final class SimulatorException extends RuntimeException {
        private final int status;

        public SimulatorException(int status, String message) {
            super(message);
            this.status = status;
        }

        public int status() {
            return status;
        }
    }
}

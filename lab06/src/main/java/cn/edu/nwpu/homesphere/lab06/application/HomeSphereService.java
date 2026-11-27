package cn.edu.nwpu.homesphere.lab06.application;

import cn.edu.nwpu.homesphere.automation.AutomationScene;
import cn.edu.nwpu.homesphere.device.AirConditioner;
import cn.edu.nwpu.homesphere.device.BathroomScale;
import cn.edu.nwpu.homesphere.device.Device;
import cn.edu.nwpu.homesphere.device.LightBulb;
import cn.edu.nwpu.homesphere.device.SmartLock;
import cn.edu.nwpu.homesphere.household.Household;
import cn.edu.nwpu.homesphere.household.Room;
import cn.edu.nwpu.homesphere.lab06.api.dto.ApiDtos.CommandResponse;
import cn.edu.nwpu.homesphere.lab06.api.dto.ApiDtos.DeviceCommandRequest;
import cn.edu.nwpu.homesphere.lab06.api.dto.ApiDtos.DeviceResponse;
import cn.edu.nwpu.homesphere.lab06.api.dto.ApiDtos.HouseholdResponse;
import cn.edu.nwpu.homesphere.lab06.api.dto.ApiDtos.SceneActionResponse;
import cn.edu.nwpu.homesphere.lab06.api.dto.ApiDtos.SceneExecutionResponse;
import cn.edu.nwpu.homesphere.lab06.api.dto.ApiDtos.SceneResponse;
import cn.edu.nwpu.homesphere.lab06.simulator.DeviceSimulator;
import cn.edu.nwpu.homesphere.lab06.simulator.SceneExecutionResult;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class HomeSphereService {
    private final DeviceSimulator simulator;

    public HomeSphereService(DeviceSimulator simulator) {
        this.simulator = simulator;
    }

    public List<HouseholdResponse> listHouseholds(int userId) {
        checkUser(userId);
        List<HouseholdResponse> result = new ArrayList<>();
        for (Household household : simulator.households()) {
            if (isMember(userId, household)) {
                String name = "家庭" + household.getHouseholdId();
                result.add(new HouseholdResponse(household.getHouseholdId(), name, household.getAddress()));
            }
        }
        return result;
    }

    public List<DeviceResponse> listDevices(int userId, int householdId) {
        Household household = requireAuthorizedHousehold(userId, householdId);
        List<DeviceResponse> result = new ArrayList<>();
        for (Device device : simulator.devices(householdId)) {
            Room room = simulator.room(householdId, device.getDeviceId());
            result.add(mapDevice(device, household, room));
        }
        return result;
    }

    public DeviceResponse getDevice(int userId, int deviceId) {
        Device device = simulator.device(deviceId);
        if (device == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "设备不存在");
        }
        Household household = findHouseholdOf(device);
        if (household == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "设备不存在");
        }
        requireAuthorizedHousehold(userId, household.getHouseholdId());
        Room room = simulator.room(household.getHouseholdId(), deviceId);
        return mapDevice(device, household, room);
    }

    public CommandResponse executeCommand(int userId, int deviceId, DeviceCommandRequest request) {
        if (request == null || request.command() == null || request.command().isBlank()) {
            throw new IllegalArgumentException("操作名称不能为空");
        }
        Device device = simulator.device(deviceId);
        if (device == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "设备不存在");
        }
        Household household = findHouseholdOf(device);
        if (household == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "设备不存在");
        }
        requireAuthorizedHousehold(userId, household.getHouseholdId());
        Map<String, Object> parameters = request.parameters() == null ? Map.of() : request.parameters();
        Device updated = simulator.command(deviceId, request.command(), parameters);
        Room room = simulator.room(household.getHouseholdId(), deviceId);
        String message = "设备 " + updated.getName() + " 已执行 " + request.command();
        return new CommandResponse(message, mapDevice(updated, household, room));
    }

    public List<SceneResponse> listScenes(int userId, int householdId) {
        requireAuthorizedHousehold(userId, householdId);
        List<SceneResponse> result = new ArrayList<>();
        for (AutomationScene scene : simulator.scenes(householdId)) {
            int count = scene.getActions() == null ? 0 : scene.getActions().size();
            result.add(new SceneResponse(scene.getSceneId(), scene.getName(), scene.getDescription(), count));
        }
        return result;
    }

    public SceneExecutionResponse triggerScene(int userId, int householdId, int sceneId) {
        requireAuthorizedHousehold(userId, householdId);
        SceneExecutionResult execution = simulator.runScene(householdId, sceneId);
        List<SceneActionResponse> actions = new ArrayList<>();
        for (SceneExecutionResult.ActionResult action : execution.actions()) {
            actions.add(new SceneActionResponse(action.index(), action.deviceId(), action.command(),
                    action.status().name(), action.message()));
        }
        return new SceneExecutionResponse(execution.sceneId(), execution.sceneName(),
                execution.successful(), actions);
    }

    public Household requireAuthorizedHousehold(int userId, int householdId) {
        checkUser(userId);
        Household household = simulator.household(householdId);
        if (household == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "家庭不存在");
        }
        if (!isMember(userId, household)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "当前演示用户无权访问该家庭");
        }
        return household;
    }

    private void checkUser(int userId) {
        if (userId <= 0) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "演示用户标识无效");
        }
    }

    private boolean isMember(int userId, Household household) {
        if (household.getAdmin() != null && household.getAdmin().getUserId() == userId) {
            return true;
        }
        for (cn.edu.nwpu.homesphere.user.User user : household.getUsers()) {
            if (user.getUserId() == userId) {
                return true;
            }
        }
        return false;
    }

    private Household findHouseholdOf(Device device) {
        for (Household household : simulator.households()) {
            Room room = simulator.room(household.getHouseholdId(), device.getDeviceId());
            if (room != null) {
                return household;
            }
        }
        return null;
    }

    private DeviceResponse mapDevice(Device device, Household household, Room room) {
        String roomName = room == null ? "未分配" : room.getName();
        int roomId = room == null ? 0 : room.getRoomId();
        return new DeviceResponse(device.getDeviceId(), household.getHouseholdId(), roomId, roomName,
                device.getName(), mapType(device), device.isOnline(), device.isPowerStatus(), mapState(device));
    }

    private String mapType(Device device) {
        if (device instanceof AirConditioner) {
            return "AIR_CONDITIONER";
        }
        if (device instanceof LightBulb) {
            return "LIGHT";
        }
        if (device instanceof SmartLock) {
            return "SMART_LOCK";
        }
        if (device instanceof BathroomScale) {
            return "BATHROOM_SCALE";
        }
        return "UNKNOWN";
    }

    private Map<String, Object> mapState(Device device) {
        Map<String, Object> state = new LinkedHashMap<>();
        if (device instanceof AirConditioner ac) {
            state.put("currentTemperature", ac.getCurrTemp());
            state.put("targetTemperature", ac.getTargetTemp());
        } else if (device instanceof LightBulb bulb) {
            state.put("brightness", bulb.getBrightness());
            state.put("colorTemperature", bulb.getColorTemp());
        } else if (device instanceof SmartLock lock) {
            state.put("locked", lock.isLocked());
            state.put("batteryLevel", lock.getBatteryLevel());
        } else if (device instanceof BathroomScale scale) {
            state.put("bodyMass", scale.getBodyMass());
            state.put("batteryLevel", scale.getBatteryLevel());
        }
        return state;
    }
}

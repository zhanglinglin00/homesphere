package cn.edu.nwpu.homesphere.lab06.simulator;

import cn.edu.nwpu.homesphere.automation.AutomationScene;
import cn.edu.nwpu.homesphere.device.Device;
import cn.edu.nwpu.homesphere.household.Household;
import cn.edu.nwpu.homesphere.household.Room;

import java.util.List;
import java.util.Map;

/**
 * In-process facade over the lab05 HomeSphere domain model.
 * Returned objects belong to the same graph loaded from household.dat.
 */
public interface DeviceSimulator {
    List<Household> households();

    Household household(int id);

    List<Device> devices(int householdId);

    Device device(int id);

    Room room(int householdId, int deviceId);

    List<AutomationScene> scenes(int householdId);

    Device command(int deviceId, String command, Map<String, Object> parameters);

    SceneExecutionResult runScene(int householdId, int sceneId);
}

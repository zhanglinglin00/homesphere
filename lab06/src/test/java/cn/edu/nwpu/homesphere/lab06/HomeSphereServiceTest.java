package cn.edu.nwpu.homesphere.lab06;

import cn.edu.nwpu.homesphere.lab06.api.dto.ApiDtos.DeviceCommandRequest;
import cn.edu.nwpu.homesphere.lab06.api.dto.ApiDtos.DeviceResponse;
import cn.edu.nwpu.homesphere.lab06.application.HomeSphereService;
import cn.edu.nwpu.homesphere.lab06.simulator.SimulatorStore;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HomeSphereServiceTest {

    private final HomeSphereService service = new HomeSphereService(new SimulatorStore());

    @Test
    void listHouseholdsOnlyAuthorized() {
        assertEquals(1, service.listHouseholds(1).size());
        assertTrue(service.listHouseholds(2).isEmpty());
    }

    @Test
    void listDevicesMapsState() {
        assertEquals(7, service.listDevices(1, 1).size());
        DeviceResponse ac = service.getDevice(1, 2929);
        assertTrue(ac.state().containsKey("targetTemperature"));
        assertEquals("主卧", ac.room());
    }

    @Test
    void forbiddenUserCannotAccessHousehold() {
        assertThrows(ResponseStatusException.class, () -> service.listDevices(2, 1));
    }

    @Test
    void invalidBrightnessDoesNotChangeDevice() {
        DeviceResponse before = service.getDevice(1, 8561);
        assertThrows(RuntimeException.class, () -> service.executeCommand(1, 8561,
                new DeviceCommandRequest("setBrightness", Map.of("brightness", 150), null, null)));
        DeviceResponse after = service.getDevice(1, 8561);
        assertEquals(before.state().get("brightness"), after.state().get("brightness"));
    }

    @Test
    void listScenesCount() {
        assertEquals(3, service.listScenes(1, 1).size());
    }
}

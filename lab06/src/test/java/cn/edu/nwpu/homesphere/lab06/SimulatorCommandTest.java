package cn.edu.nwpu.homesphere.lab06;

import cn.edu.nwpu.homesphere.device.AirConditioner;
import cn.edu.nwpu.homesphere.device.Device;
import cn.edu.nwpu.homesphere.device.SmartLock;
import cn.edu.nwpu.homesphere.lab06.simulator.SimulatorStore;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SimulatorCommandTest {

    private final SimulatorStore simulator = new SimulatorStore();

    @Test
    void powerOnChangesPowerStatus() {
        Device device = simulator.command(2929, "powerOn", Map.of());
        assertTrue(device.isPowerStatus());
    }

    @Test
    void outOfRangeTemperatureRejectedAndStateKept() {
        AirConditioner ac = (AirConditioner) simulator.device(2929);
        double before = ac.getTargetTemp();
        assertThrows(RuntimeException.class,
                () -> simulator.command(2929, "setTemperature", Map.of("temperature", 35)));
        assertEquals(before, ac.getTargetTemp(), 1e-9);
    }

    @Test
    void unlockLockIsRejected() {
        SmartLock lock = (SmartLock) simulator.device(2278);
        boolean before = lock.isLocked();
        SimulatorStore.SimulatorException exception = assertThrows(SimulatorStore.SimulatorException.class,
                () -> simulator.command(2278, "setLocked", Map.of("locked", false)));
        assertEquals(403, exception.status());
        assertEquals(before, lock.isLocked());
    }

    @Test
    void unknownCommandRejected() {
        assertThrows(RuntimeException.class,
                () -> simulator.command(1205, "reboot", Map.of()));
        Device device = simulator.device(1205);
        assertFalse(device.isPowerStatus());
    }
}

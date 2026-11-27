package cn.edu.nwpu.homesphere.lab06.agent;

import cn.edu.nwpu.homesphere.automation.AutomationScene;
import cn.edu.nwpu.homesphere.device.AirConditioner;
import cn.edu.nwpu.homesphere.device.Device;
import cn.edu.nwpu.homesphere.device.LightBulb;
import cn.edu.nwpu.homesphere.device.SmartLock;
import cn.edu.nwpu.homesphere.lab06.api.dto.ApiDtos.AgentEvent;
import cn.edu.nwpu.homesphere.lab06.application.HomeSphereService;
import cn.edu.nwpu.homesphere.lab06.simulator.DeviceSimulator;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class NaturalLanguageDeviceAgent {
    private static final Pattern NUMBER = Pattern.compile("(\\d+)");

    private final ChatClient.Builder chatClientBuilder;
    private final HomeSphereService homeSphereService;
    private final DeviceSimulator simulator;

    public NaturalLanguageDeviceAgent(ChatClient.Builder chatClientBuilder,
                                      HomeSphereService homeSphereService,
                                      DeviceSimulator simulator) {
        this.chatClientBuilder = chatClientBuilder;
        this.homeSphereService = homeSphereService;
        this.simulator = simulator;
    }

    public AgentRunResult runWithResults(int userId, int authorizedHouseholdId, String message) {
        AgentCommandTools tools = new AgentCommandTools(userId, authorizedHouseholdId,
                homeSphereService, simulator, 10);
        List<AgentEvent> events = new ArrayList<>();

        AutomationScene scene = matchScene(message, authorizedHouseholdId);
        if (scene != null) {
            String result = tools.executeScene(scene.getName());
            events.add(new AgentEvent("scene_agent", decide(result), result, null));
            return new AgentRunResult(buildAnswer(events, message), events);
        }

        List<Device> devices = simulator.devices(authorizedHouseholdId);
        int planned = 0;
        for (Device device : devices) {
            if (planned >= 10) {
                break;
            }
            DevicePlan plan = planCommand(message, device);
            if (plan == null) {
                continue;
            }
            String result = tools.executeDeviceCommand(device.getDeviceId(), plan.command(), plan.parameter());
            events.add(new AgentEvent("device_command", decide(result), result, device.getDeviceId()));
            planned++;
        }
        if (events.isEmpty()) {
            events.add(new AgentEvent("natural_language_device_agent", "FAILED",
                    "没能从指令中识别出可执行的设备操作", null));
        }
        return new AgentRunResult(buildAnswer(events, message), events);
    }

    private AutomationScene matchScene(String message, int householdId) {
        for (AutomationScene scene : simulator.scenes(householdId)) {
            if (scene.getName() != null && message.contains(scene.getName())) {
                return scene;
            }
        }
        return null;
    }

    private DevicePlan planCommand(String message, Device device) {
        if (!message.contains(device.getName())) {
            return null;
        }
        if (device instanceof SmartLock) {
            boolean unlock = message.contains("解锁");
            return new DevicePlan("setLocked", unlock ? "false" : "true");
        }
        if (device instanceof LightBulb) {
            if (message.contains("亮度")) {
                String number = extractNumber(message);
                return number == null ? null : new DevicePlan("setBrightness", number);
            }
            if (message.contains("色温")) {
                String number = extractNumber(message);
                return number == null ? null : new DevicePlan("setColorTemperature", number);
            }
            return powerPlan(message);
        }
        if (device instanceof AirConditioner) {
            if (message.contains("温度") || message.contains("度")) {
                String number = extractNumber(message);
                return number == null ? null : new DevicePlan("setTemperature", number);
            }
            return powerPlan(message);
        }
        return null;
    }

    private DevicePlan powerPlan(String message) {
        if (message.contains("关闭") || message.contains("关")) {
            return new DevicePlan("powerOff", "");
        }
        if (message.contains("打开") || message.contains("开")) {
            return new DevicePlan("powerOn", "");
        }
        return null;
    }

    private String extractNumber(String message) {
        Matcher matcher = NUMBER.matcher(message);
        return matcher.find() ? matcher.group(1) : null;
    }

    private String decide(String result) {
        return result != null && result.startsWith("OK") ? "SUCCEEDED" : "FAILED";
    }

    private String buildAnswer(List<AgentEvent> events, String message) {
        long ok = events.stream()
                .filter(e -> "SUCCEEDED".equals(e.decision()) || "EXECUTED".equals(e.decision()))
                .count();
        String fallback = "已处理 " + events.size() + " 项操作，成功 " + ok + " 项，详见下方事件。";
        try {
            String summary = chatClientBuilder.build().prompt()
                    .user("用户指令：" + message + "\n执行结果：" + summarize(events) + "\n请用一两句话总结执行结果。")
                    .call().content();
            return summary == null || summary.isBlank() ? fallback : summary;
        } catch (Exception e) {
            return fallback;
        }
    }

    private String summarize(List<AgentEvent> events) {
        StringBuilder builder = new StringBuilder();
        for (AgentEvent event : events) {
            builder.append(event.summary()).append("；");
        }
        return builder.toString();
    }

    private record DevicePlan(String command, String parameter) {
    }

    public record AgentRunResult(String answer, List<AgentEvent> events) {
        public AgentRunResult {
            events = List.copyOf(events);
        }
    }
}

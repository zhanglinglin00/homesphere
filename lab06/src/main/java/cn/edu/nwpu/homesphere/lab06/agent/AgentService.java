package cn.edu.nwpu.homesphere.lab06.agent;

import cn.edu.nwpu.homesphere.automation.AutomationScene;
import cn.edu.nwpu.homesphere.device.Device;
import cn.edu.nwpu.homesphere.household.Household;
import cn.edu.nwpu.homesphere.lab06.api.dto.ApiDtos.AgentEvent;
import cn.edu.nwpu.homesphere.lab06.api.dto.ApiDtos.AgentRequest;
import cn.edu.nwpu.homesphere.lab06.api.dto.ApiDtos.AgentResponse;
import cn.edu.nwpu.homesphere.lab06.api.dto.ApiDtos.AuditResponse;
import cn.edu.nwpu.homesphere.lab06.api.dto.ApiDtos.CommandResponse;
import cn.edu.nwpu.homesphere.lab06.api.dto.ApiDtos.DeviceCommandRequest;
import cn.edu.nwpu.homesphere.lab06.api.dto.ApiDtos.DeviceResponse;
import cn.edu.nwpu.homesphere.lab06.api.dto.ApiDtos.KnowledgeRequest;
import cn.edu.nwpu.homesphere.lab06.api.dto.ApiDtos.KnowledgeResponse;
import cn.edu.nwpu.homesphere.lab06.application.HomeSphereService;
import cn.edu.nwpu.homesphere.lab06.rag.KnowledgeService;
import cn.edu.nwpu.homesphere.lab06.simulator.DeviceSimulator;
import cn.edu.nwpu.homesphere.lab06.simulator.SceneExecutionResult;
import org.springframework.stereotype.Service;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.UUID;

@Service
public class AgentService {
    private final HomeSphereService homeSphereService;
    private final KnowledgeService knowledgeService;
    private final DeviceSimulator simulator;
    private final NaturalLanguageDeviceAgent naturalLanguageDeviceAgent;
    private final List<AuditEntry> auditLog = Collections.synchronizedList(new ArrayList<>());
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

    public AgentService(HomeSphereService homeSphereService,
                        KnowledgeService knowledgeService,
                        DeviceSimulator simulator,
                        NaturalLanguageDeviceAgent naturalLanguageDeviceAgent) {
        this.homeSphereService = homeSphereService;
        this.knowledgeService = knowledgeService;
        this.simulator = simulator;
        this.naturalLanguageDeviceAgent = naturalLanguageDeviceAgent;
    }

    public AgentResponse run(int userId, AgentRequest request) {
        if (request == null || request.message() == null || request.message().isBlank()) {
            throw new IllegalArgumentException("指令内容不能为空");
        }
        Integer householdId = request.householdId();
        if (householdId == null) {
            throw new IllegalArgumentException("缺少家庭标识");
        }
        Household household = homeSphereService.requireAuthorizedHousehold(userId, householdId);
        List<AgentEvent> events = new ArrayList<>();
        String answer;
        String tool = request.tool() == null ? "natural_language_device_agent" : request.tool();

        switch (tool) {
            case "list_devices" -> {
                for (Device device : simulator.devices(householdId)) {
                    events.add(new AgentEvent("list_devices", "SUCCEEDED",
                            device.getName() + " · ID " + device.getDeviceId(), device.getDeviceId()));
                }
                answer = "当前家庭共有 " + events.size() + " 台设备。";
            }
            case "device_status" -> {
                if (request.deviceId() == null) {
                    throw new IllegalArgumentException("缺少设备标识");
                }
                DeviceResponse device = homeSphereService.getDevice(userId, request.deviceId());
                events.add(new AgentEvent("device_status", "SUCCEEDED", describe(device), device.id()));
                answer = "设备状态已查询。";
            }
            case "device_command" -> {
                if (request.deviceId() == null || request.command() == null) {
                    throw new IllegalArgumentException("缺少设备标识或命令");
                }
                CommandResponse response = homeSphereService.executeCommand(userId, request.deviceId(),
                        new DeviceCommandRequest(request.command(), request.parameters(), null, null));
                events.add(new AgentEvent("device_command", "SUCCEEDED", response.message(), request.deviceId()));
                answer = response.message();
            }
            case "scene_agent" -> {
                AutomationScene scene = matchScene(request.message(), householdId);
                if (scene == null) {
                    throw new IllegalArgumentException("当前家庭没有这个场景");
                }
                SceneExecutionResult result = simulator.runScene(householdId, scene.getSceneId());
                for (SceneExecutionResult.ActionResult action : result.actions()) {
                    events.add(new AgentEvent("scene_agent", action.status().name(),
                            action.command() + "：" + action.message(), action.deviceId()));
                }
                answer = result.successful() ? "场景「" + scene.getName() + "」执行完成。" : "场景执行存在失败动作。";
            }
            case "knowledge_search" -> {
                KnowledgeResponse knowledge = knowledgeService.ask(new KnowledgeRequest(request.message()));
                events.add(new AgentEvent("knowledge_search", knowledge.abstained() ? "ABSTAINED" : "SUCCEEDED",
                        "引用 " + knowledge.citations().size() + " 条来源", null));
                answer = knowledge.answer();
            }
            default -> {
                NaturalLanguageDeviceAgent.AgentRunResult result =
                        naturalLanguageDeviceAgent.runWithResults(userId, householdId, request.message());
                events.addAll(result.events());
                answer = result.answer();
            }
        }

        for (AgentEvent event : events) {
            auditLog.add(new AuditEntry(userId, dateFormat.format(new Date()), event.tool(),
                    event.decision(), householdId, event.deviceId(), event.summary()));
        }
        return new AgentResponse(UUID.randomUUID().toString(), answer, events);
    }

    public List<AuditResponse> audit(int userId) {
        List<AuditResponse> result = new ArrayList<>();
        synchronized (auditLog) {
            for (AuditEntry entry : auditLog) {
                if (entry.userId == userId) {
                    result.add(new AuditResponse(entry.at, entry.tool, entry.decision, entry.householdId,
                            entry.deviceId, entry.summary));
                }
            }
        }
        return result;
    }

    private AutomationScene matchScene(String message, int householdId) {
        for (AutomationScene scene : simulator.scenes(householdId)) {
            if (scene.getName() != null && message.contains(scene.getName())) {
                return scene;
            }
        }
        return null;
    }

    private String describe(DeviceResponse device) {
        String online = device.online() ? "在线" : "离线";
        String power = device.powerOn() ? "已开启" : "已关闭";
        return device.name() + "，" + online + "，" + power + "，状态：" + device.state();
    }

    private static final class AuditEntry {
        private final int userId;
        private final String at;
        private final String tool;
        private final String decision;
        private final int householdId;
        private final Integer deviceId;
        private final String summary;

        private AuditEntry(int userId, String at, String tool, String decision, int householdId,
                           Integer deviceId, String summary) {
            this.userId = userId;
            this.at = at;
            this.tool = tool;
            this.decision = decision;
            this.householdId = householdId;
            this.deviceId = deviceId;
            this.summary = summary;
        }
    }
}

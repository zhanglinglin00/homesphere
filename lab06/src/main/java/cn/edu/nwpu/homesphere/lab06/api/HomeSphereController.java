package cn.edu.nwpu.homesphere.lab06.api;

import cn.edu.nwpu.homesphere.lab06.agent.AgentService;
import cn.edu.nwpu.homesphere.lab06.application.HomeSphereService;
import cn.edu.nwpu.homesphere.lab06.api.dto.ApiDtos.AgentRequest;
import cn.edu.nwpu.homesphere.lab06.api.dto.ApiDtos.AgentResponse;
import cn.edu.nwpu.homesphere.lab06.api.dto.ApiDtos.AuditResponse;
import cn.edu.nwpu.homesphere.lab06.api.dto.ApiDtos.CommandResponse;
import cn.edu.nwpu.homesphere.lab06.api.dto.ApiDtos.DeviceCommandRequest;
import cn.edu.nwpu.homesphere.lab06.api.dto.ApiDtos.DeviceResponse;
import cn.edu.nwpu.homesphere.lab06.api.dto.ApiDtos.HealthResponse;
import cn.edu.nwpu.homesphere.lab06.api.dto.ApiDtos.HouseholdResponse;
import cn.edu.nwpu.homesphere.lab06.api.dto.ApiDtos.KnowledgeRequest;
import cn.edu.nwpu.homesphere.lab06.api.dto.ApiDtos.KnowledgeResponse;
import cn.edu.nwpu.homesphere.lab06.api.dto.ApiDtos.SceneExecutionResponse;
import cn.edu.nwpu.homesphere.lab06.api.dto.ApiDtos.SceneResponse;
import cn.edu.nwpu.homesphere.lab06.rag.KnowledgeService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class HomeSphereController {
    private final HomeSphereService homeSphereService;
    private final KnowledgeService knowledgeService;
    private final AgentService agentService;

    public HomeSphereController(HomeSphereService homeSphereService,
                                KnowledgeService knowledgeService,
                                AgentService agentService) {
        this.homeSphereService = homeSphereService;
        this.knowledgeService = knowledgeService;
        this.agentService = agentService;
    }

    @GetMapping("/health")
    public HealthResponse health() {
        return new HealthResponse("UP", "1.0.0");
    }

    @GetMapping("/households")
    public List<HouseholdResponse> households(
            @RequestHeader(name = "X-User-Id", defaultValue = "1") int userId) {
        return homeSphereService.listHouseholds(userId);
    }

    @GetMapping("/households/{householdId}/devices")
    public List<DeviceResponse> devices(
            @RequestHeader(name = "X-User-Id", defaultValue = "1") int userId,
            @PathVariable("householdId") int householdId) {
        return homeSphereService.listDevices(userId, householdId);
    }

    @GetMapping("/devices/{deviceId}")
    public DeviceResponse device(
            @RequestHeader(name = "X-User-Id", defaultValue = "1") int userId,
            @PathVariable("deviceId") int deviceId) {
        return homeSphereService.getDevice(userId, deviceId);
    }

    @PostMapping("/devices/{deviceId}/commands")
    public CommandResponse command(
            @RequestHeader(name = "X-User-Id", defaultValue = "1") int userId,
            @PathVariable("deviceId") int deviceId,
            @RequestBody DeviceCommandRequest request) {
        return homeSphereService.executeCommand(userId, deviceId, request);
    }

    @GetMapping("/households/{householdId}/scenes")
    public List<SceneResponse> scenes(
            @RequestHeader(name = "X-User-Id", defaultValue = "1") int userId,
            @PathVariable("householdId") int householdId) {
        return homeSphereService.listScenes(userId, householdId);
    }

    @PostMapping("/households/{householdId}/scenes/{sceneId}/trigger")
    public SceneExecutionResponse triggerScene(
            @RequestHeader(name = "X-User-Id", defaultValue = "1") int userId,
            @PathVariable("householdId") int householdId,
            @PathVariable("sceneId") int sceneId) {
        return homeSphereService.triggerScene(userId, householdId, sceneId);
    }

    @PostMapping("/knowledge/ask")
    public KnowledgeResponse ask(@RequestBody KnowledgeRequest request) {
        return knowledgeService.ask(request);
    }

    @PostMapping("/agent/sessions")
    public AgentResponse agent(
            @RequestHeader(name = "X-User-Id", defaultValue = "1") int userId,
            @RequestBody AgentRequest request) {
        return agentService.run(userId, request);
    }

    @GetMapping("/agent/audit")
    public List<AuditResponse> audit(
            @RequestHeader(name = "X-User-Id", defaultValue = "1") int userId) {
        return agentService.audit(userId);
    }
}

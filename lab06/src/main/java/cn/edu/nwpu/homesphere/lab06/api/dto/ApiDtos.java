package cn.edu.nwpu.homesphere.lab06.api.dto;

import java.util.List;
import java.util.Map;

public final class ApiDtos {
    private ApiDtos() {
    }

    public record HealthResponse(String status, String version) {
    }

    public record HouseholdResponse(int id, String name, String address) {
    }

    public record DeviceResponse(int id, int householdId, int roomId, String room, String name,
                                 String type, boolean online, boolean powerOn, Map<String, Object> state) {
    }

    public record DeviceCommandRequest(String command, Map<String, Object> parameters,
                                       String confirmationToken, String idempotencyKey) {
    }

    public record CommandResponse(String message, DeviceResponse device) {
    }

    public record SceneResponse(int sceneId, String name, String description, int actionCount) {
    }

    public record SceneActionResponse(int index, int deviceId, String command, String status, String message) {
    }

    public record SceneExecutionResponse(int sceneId, String sceneName, boolean successful,
                                         List<SceneActionResponse> actions) {
        public SceneExecutionResponse {
            actions = List.copyOf(actions);
        }
    }

    public record KnowledgeRequest(String question) {
    }

    public record Citation(String sourceId, String title, String section) {
    }

    public record KnowledgeResponse(String question, String answer, boolean abstained, List<Citation> citations) {
        public KnowledgeResponse {
            citations = List.copyOf(citations);
        }
    }

    public record AgentRequest(String message, Integer householdId, String tool, Integer deviceId,
                               String command, Map<String, Object> parameters, String confirmationToken) {
    }

    public record AgentEvent(String tool, String decision, String summary, Integer deviceId) {
    }

    public record AgentResponse(String sessionId, String answer, List<AgentEvent> events) {
        public AgentResponse {
            events = List.copyOf(events);
        }
    }

    public record AuditResponse(String at, String tool, String decision, int householdId,
                                Integer deviceId, String resultSummary) {
    }

    public record ProblemResponse(String type, String title, int status, String detail,
                                  String instance, String traceId) {
    }
}

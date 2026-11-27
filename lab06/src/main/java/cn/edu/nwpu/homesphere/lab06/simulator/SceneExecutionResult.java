package cn.edu.nwpu.homesphere.lab06.simulator;

import java.util.List;

public record SceneExecutionResult(int sceneId, String sceneName, boolean successful,
                                  List<ActionResult> actions) {
    public SceneExecutionResult {
        actions = List.copyOf(actions);
    }

    public record ActionResult(int index, int deviceId, String command, Status status, String message) {
    }

    public enum Status {
        SUCCEEDED,
        FAILED,
        NOT_RUN
    }
}

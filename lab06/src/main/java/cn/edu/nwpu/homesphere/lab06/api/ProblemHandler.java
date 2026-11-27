package cn.edu.nwpu.homesphere.lab06.api;

import cn.edu.nwpu.homesphere.lab06.api.dto.ApiDtos.ProblemResponse;
import cn.edu.nwpu.homesphere.lab06.simulator.SimulatorStore;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.UUID;

@RestControllerAdvice
public class ProblemHandler {
    private static final Logger LOGGER = LoggerFactory.getLogger(ProblemHandler.class);

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ProblemResponse> badRequest(IllegalArgumentException exception,
                                                      HttpServletRequest request) {
        return problem(HttpStatus.BAD_REQUEST, exception.getMessage(), request);
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ProblemResponse> malformedRequest(HttpServletRequest request) {
        return problem(HttpStatus.BAD_REQUEST, "请求格式或参数类型无效。", request);
    }

    @ExceptionHandler(SimulatorStore.SimulatorException.class)
    public ResponseEntity<ProblemResponse> simulatorFailure(SimulatorStore.SimulatorException exception,
                                                            HttpServletRequest request) {
        HttpStatus status = HttpStatus.valueOf(exception.status());
        return problem(status, exception.getMessage(), request);
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ProblemResponse> requestFailure(ResponseStatusException exception,
                                                          HttpServletRequest request) {
        HttpStatus status = HttpStatus.valueOf(exception.getStatusCode().value());
        return problem(status, exception.getReason(), request);
    }

    @ExceptionHandler(UnsupportedOperationException.class)
    public ResponseEntity<ProblemResponse> notImplemented(HttpServletRequest request) {
        return problem(HttpStatus.NOT_IMPLEMENTED,
                "当前接口尚未完成，请先实现对应的实验任务。", request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemResponse> internalError(Exception exception, HttpServletRequest request) {
        LOGGER.error("Unhandled request failure for {}", request.getRequestURI(), exception);
        return problem(HttpStatus.INTERNAL_SERVER_ERROR,
                "服务器处理请求时发生错误。", request);
    }

    private static ResponseEntity<ProblemResponse> problem(HttpStatus status, String detail,
                                                           HttpServletRequest request) {
        ProblemResponse body = new ProblemResponse("about:blank", status.getReasonPhrase(),
                status.value(), detail == null ? status.getReasonPhrase() : detail,
                request.getRequestURI(), UUID.randomUUID().toString());
        return ResponseEntity.status(status).body(body);
    }
}

package com.lihewu.weblogmodulecommon.exception;

import com.lihewu.weblogmodulecommon.enums.ResponseCodeEnum;
import com.lihewu.weblogmodulecommon.utils.Response;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.stream.Collectors;

import static com.lihewu.weblogmodulecommon.enums.ResponseCodeEnum.*;

@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler(BizException.class)
    public ResponseEntity<Response<Void>> handleBusiness(BizException exception) {
        ResponseCodeEnum code = exception.getCode();
        return ResponseEntity.status(code.getStatus()).body(failure(code));
    }

    // 由 Spring MVC 决定协议状态及 Allow 等响应头，仅统一响应体。
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body, HttpHeaders headers,
                                                              HttpStatus status, WebRequest request) {
        Response<Void> error;
        if (ex instanceof BindException) {
            error = validationError((BindException) ex);
        } else if (ex instanceof HttpMessageNotReadableException) {
            error = failure(INVALID_BODY);
        } else {
            error = statusError(status, ex);
        }
        return new ResponseEntity<>(error, headers, status);
    }

    private Response<Void> validationError(BindException ex) {
        // 类型绑定错误可能包含原始输入，只拼接约束消息。
        String messages = ex.getAllErrors().stream()
                .filter(error -> !(error instanceof FieldError) || !((FieldError) error).isBindingFailure())
                .map(ObjectError::getDefaultMessage)
                .filter(message -> message != null && !message.isEmpty())
                .collect(Collectors.joining(", "));
        return messages.isEmpty() ? failure(PARAM_NOT_VALID)
                : Response.fail(PARAM_NOT_VALID.getErrorCode(), messages);
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Response<Void>> handleStatus(ResponseStatusException ex) {
        return ResponseEntity.status(ex.getStatus()).body(statusError(ex.getStatus(), ex));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Response<Void>> handleUnexpected(Exception ex) {
        ResponseStatus declared = AnnotatedElementUtils.findMergedAnnotation(ex.getClass(), ResponseStatus.class);
        HttpStatus status = declared == null ? HttpStatus.INTERNAL_SERVER_ERROR : declared.code();
        return ResponseEntity.status(status).body(statusError(status, ex));
    }

    private Response<Void> statusError(HttpStatus status, Exception ex) {
        if (status.is5xxServerError()) {
            log.error("请求处理失败，异常类型={}", ex.getClass().getName());
            return failure(SYSTEM_ERROR);
        }
        return failure(status == HttpStatus.BAD_REQUEST ? PARAM_NOT_VALID : REQUEST_FAILED);
    }

    private Response<Void> failure(ResponseCodeEnum code) {
        return Response.fail(code.getErrorCode(), code.getErrorMessage());
    }
}

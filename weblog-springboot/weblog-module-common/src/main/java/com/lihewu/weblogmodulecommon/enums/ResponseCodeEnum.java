package com.lihewu.weblogmodulecommon.enums;

import com.lihewu.weblogmodulecommon.exception.BaseExceptionInterface;
import org.springframework.http.HttpStatus;

/**
 * 统一响应异常码，后续可按业务场景扩展。
 */
public enum ResponseCodeEnum implements BaseExceptionInterface {

    SYSTEM_ERROR("10000", "出错啦，后台正在努力修复中...", HttpStatus.INTERNAL_SERVER_ERROR),
    PARAM_NOT_VALID("10001", "参数错误", HttpStatus.BAD_REQUEST),
    INVALID_BODY("10002", "请求体格式错误", HttpStatus.BAD_REQUEST),
    REQUEST_FAILED("10003", "请求失败", HttpStatus.BAD_REQUEST),
    BUSINESS_ERROR("10004", "业务处理失败", HttpStatus.BAD_REQUEST);

    private final String errorCode;
    private final String errorMessage;
    private final HttpStatus status;

    ResponseCodeEnum(String errorCode, String errorMessage, HttpStatus status) {
        this.errorCode = errorCode;
        this.errorMessage = errorMessage;
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }

    @Override
    public String getErrorCode() {
        return errorCode;
    }

    @Override
    public String getErrorMessage() {
        return errorMessage;
    }
}

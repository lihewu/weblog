package com.lihewu.weblogmodulecommon.exception;

import com.lihewu.weblogmodulecommon.enums.ResponseCodeEnum;

/** 仅允许返回经过审核的枚举消息。 */
public class BizException extends RuntimeException {

    private final ResponseCodeEnum code;

    public BizException(ResponseCodeEnum code) {
        super(code.getErrorMessage());
        this.code = code;
    }

    public ResponseCodeEnum getCode() {
        return code;
    }
}

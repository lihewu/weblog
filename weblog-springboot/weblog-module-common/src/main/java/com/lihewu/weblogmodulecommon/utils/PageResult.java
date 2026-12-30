package com.lihewu.weblogmodulecommon.utils;

import com.lihewu.weblogmodulecommon.enums.ResponseCodeEnum;
import com.lihewu.weblogmodulecommon.exception.BizException;

import java.util.List;

public record PageResult<T>(List<T> items, long total, int page, int size) {
    public static long offset(int page, int size) {
        if (page < 1 || size < 1 || size > 100) throw new BizException(ResponseCodeEnum.PARAM_NOT_VALID);
        return (long) (page - 1) * size;
    }
}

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
    BUSINESS_ERROR("10004", "业务处理失败", HttpStatus.BAD_REQUEST),
    UNAUTHENTICATED("11001", "请先登录", HttpStatus.UNAUTHORIZED),
    INVALID_LOGIN("11002", "用户名或密码错误", HttpStatus.UNAUTHORIZED),
    ACCESS_DENIED("11003", "请求未获授权", HttpStatus.FORBIDDEN),
    INVALID_CSRF("11004", "请求验证失败，请刷新后重试", HttpStatus.FORBIDDEN),
    LOGIN_LIMIT("11005", "登录尝试过多，请稍后再试", HttpStatus.TOO_MANY_REQUESTS),
    ARTICLE_MISSING("12001", "文章不存在", HttpStatus.NOT_FOUND),
    SLUG_CONFLICT("12002", "文章地址已被使用", HttpStatus.CONFLICT),
    ARTICLE_CHANGED("12003", "文章已更新，请核对最新内容再保存", HttpStatus.CONFLICT),
    ARTICLE_STATE("12004", "文章状态不允许此操作", HttpStatus.CONFLICT),
    EMPTY_ARTICLE("12005", "发布文章需要填写正文", HttpStatus.BAD_REQUEST),
    TOPIC_MISSING("13001", "分类或标签不存在", HttpStatus.NOT_FOUND),
    TOPIC_DUPLICATE("13002", "该名称已存在", HttpStatus.CONFLICT),
    TOPIC_USED("13003", "仍有关联文章，不能停用", HttpStatus.CONFLICT),
    TOPIC_CHANGED("13004", "分类或标签已更新，请刷新后重试", HttpStatus.CONFLICT),
    TOPIC_UNAVAILABLE("13005", "分类或标签不可用", HttpStatus.BAD_REQUEST);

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

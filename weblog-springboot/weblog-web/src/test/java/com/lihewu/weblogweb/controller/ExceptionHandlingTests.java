package com.lihewu.weblogweb.controller;

import com.lihewu.weblogmodulecommon.enums.ResponseCodeEnum;
import com.lihewu.weblogmodulecommon.exception.BizException;
import com.lihewu.weblogmodulecommon.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.ErrorResponseException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ExceptionHandlingTests {

    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new TestController(), new FailureController())
            .setControllerAdvice(new GlobalExceptionHandler()).build();

    @ParameterizedTest
    @ValueSource(strings = {"", "{", "{\"age\":\"private-marker\"}"})
    void unreadableBodiesHaveSafeJsonErrors(String input) throws Exception {
        mvc.perform(post("/test").contentType(MediaType.APPLICATION_JSON).content(input))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.errorCode").value("10002"))
                .andExpect(jsonPath("$.message").value("请求体格式错误"))
                .andExpect(content().string(not(containsString("private-marker"))));
    }

    @Test
    void businessFailureUsesPublishedCodeAndMessage() throws Exception {
        mvc.perform(get("/business"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.errorCode").value("10004"))
                .andExpect(jsonPath("$.message").value("业务处理失败"));
    }

    @Test
    void internalErrorDoesNotExposeDetails() throws Exception {
        mvc.perform(get("/unexpected"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.errorCode").value("10000"))
                .andExpect(jsonPath("$.message").value(ResponseCodeEnum.SYSTEM_ERROR.getErrorMessage()))
                .andExpect(jsonPath("$.trace").doesNotExist())
                .andExpect(content().string(not(containsString("private-marker"))));
    }

    @Test
    void explicitHttpStatusSurvivesWithoutReason() throws Exception {
        mvc.perform(get("/missing"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value("10003"))
                .andExpect(content().string(not(containsString("private-marker"))));
    }

    @Test
    void frameworkErrorsKeepStatusAndHeaders() throws Exception {
        mvc.perform(get("/test"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(header().string("Allow", containsString("POST")))
                .andExpect(jsonPath("$.success").value(false));
        mvc.perform(post("/test").contentType(MediaType.TEXT_PLAIN).content("text"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void springErrorResponseKeepsHeadersButHidesProblemDetails() throws Exception {
        mvc.perform(get("/limited"))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().string("Retry-After", "60"))
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.errorCode").value("10003"))
                .andExpect(jsonPath("$.message").value("请求失败"))
                .andExpect(content().string(not(containsString("private-marker"))));
    }

    @RestController
    class FailureController {
        @GetMapping("/limited")
        public void limited() {
            ErrorResponseException failure = new ErrorResponseException(HttpStatus.TOO_MANY_REQUESTS);
            failure.getHeaders().set("Retry-After", "60");
            failure.setDetail("private-marker");
            throw failure;
        }

        @GetMapping("/business")
        public void business() {
            throw new BizException(ResponseCodeEnum.BUSINESS_ERROR);
        }

        @GetMapping("/unexpected")
        public void unexpected() {
            throw new IllegalStateException("private-marker");
        }

        @GetMapping("/missing")
        public void missing() {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "private-marker");
        }
    }
}

package com.lihewu.weblogweb.auth;

import com.lihewu.weblogmoduleadmin.auth.LoginAttempts;
import com.lihewu.weblogmodulecommon.enums.ResponseCodeEnum;
import com.lihewu.weblogmodulecommon.exception.BizException;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.BadCredentialsException;

import java.time.Clock;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class LoginAttemptsTests {
    private final Clock clock = mock(Clock.class);
    private final LoginAttempts attempts = new LoginAttempts(clock);

    @Test
    void waitsFiveMinutesAfterFifthFailureAndNormalizesUsername() {
        for (int i = 0; i < 5; i++) {
            when(clock.millis()).thenReturn(i * 10_000L);
            failure();
        }
        when(clock.millis()).thenReturn(339_999L);
        assertThatThrownBy(() -> attempts.check("Writer", "other", () -> true))
                .isInstanceOfSatisfying(BizException.class,
                        ex -> assertThat(ex.getCode()).isEqualTo(ResponseCodeEnum.LOGIN_LIMIT));
        when(clock.millis()).thenReturn(340_000L);
        assertThat(attempts.check("Writer", "other", () -> true)).isTrue();
    }

    @Test
    void successfulAttemptBreaksConsecutiveFailures() {
        for (int i = 0; i < 4; i++) failure();
        assertThat(attempts.check("writer", "source", () -> true)).isTrue();
        failure();
        assertThat(attempts.check("writer", "source", () -> true)).isTrue();
    }

    private void failure() {
        assertThatThrownBy(() -> attempts.check("writer", "source", () -> {
            throw new BadCredentialsException("测试失败");
        })).isInstanceOfSatisfying(BizException.class,
                ex -> assertThat(ex.getCode()).isEqualTo(ResponseCodeEnum.INVALID_LOGIN));
    }
}

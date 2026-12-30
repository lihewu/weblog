package com.lihewu.weblogmoduleadmin.auth;

import com.lihewu.weblogmodulecommon.enums.ResponseCodeEnum;
import com.lihewu.weblogmodulecommon.exception.BizException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;

/** 单实例窗口。账号和连接来源分别计数，在 BCrypt 执行前预留并发名额。 */
@Component
public class LoginAttempts {
    private static final long WINDOW = Duration.ofMinutes(5).toMillis();
    private static final int MAX_FAILURES = 5;
    private static final int MAX_KEYS = 4096;
    private final Map<String, Counter> counters = new HashMap<>();
    private final Clock clock;

    public LoginAttempts() {
        this(Clock.systemUTC());
    }

    public LoginAttempts(Clock clock) {
        this.clock = clock;
    }

    public <T> T check(String username, String source, Supplier<T> authenticate) {
        String account = "user:" + username.toLowerCase(Locale.ROOT);
        String origin = "ip:" + source;
        synchronized (counters) {
            long now = clock.millis();
            counters.values().removeIf(counter -> counter.expired(now));
            if (counters.size() > MAX_KEYS - 2 || busy(account) || busy(origin)) {
                throw new BizException(ResponseCodeEnum.LOGIN_LIMIT);
            }
            counters.computeIfAbsent(account, key -> new Counter()).pending++;
            counters.computeIfAbsent(origin, key -> new Counter()).pending++;
        }
        boolean success = false;
        boolean failed = false;
        try {
            T result = authenticate.get();
            success = true;
            return result;
        } catch (BadCredentialsException ex) {
            failed = true;
            throw new BizException(ResponseCodeEnum.INVALID_LOGIN);
        } finally {
            synchronized (counters) {
                long now = clock.millis();
                counters.get(account).complete(success, failed, now);
                counters.get(origin).complete(success, failed, now);
            }
        }
    }

    private boolean busy(String key) {
        Counter counter = counters.get(key);
        return counter != null && counter.pending + counter.failures.size() >= MAX_FAILURES;
    }

    private static final class Counter {
        final ArrayDeque<Long> failures = new ArrayDeque<>();
        int pending;

        boolean expired(long now) {
            // 满五次时从最后一次失败起完整限制五分钟。
            if (failures.size() >= MAX_FAILURES) {
                if (failures.getLast() + WINDOW <= now) failures.clear();
            } else {
                while (!failures.isEmpty() && failures.getFirst() + WINDOW <= now) failures.removeFirst();
            }
            return pending == 0 && failures.isEmpty();
        }

        void complete(boolean success, boolean failed, long now) {
            expired(now);
            pending--;
            if (success) failures.clear();
            if (failed) failures.addLast(now);
        }
    }
}

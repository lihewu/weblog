package com.lihewu.weblogmodulecommon.aspect;

import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;

import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Aspect
@Component
@Slf4j
public class ApiOperationLogAspect {

    private static final String TRACE_ID = "traceId";

    // 仅记录静态描述和执行元数据，避免序列化请求、响应或异常中的敏感信息。
    @Around("@annotation(operation)")
    public Object doAround(ProceedingJoinPoint joinPoint, ApiOperationLog operation) throws Throwable {
        long start = System.nanoTime();
        String previous = MDC.get(TRACE_ID);
        if (previous == null) {
            MDC.put(TRACE_ID, UUID.randomUUID().toString());
        }
        try {
            Object result = joinPoint.proceed();
            log.info("操作={} 方法={} 耗时={}ms", operation.description(),
                    joinPoint.getSignature().toShortString(), elapsedMillis(start));
            return result;
        } catch (Throwable failure) {
            log.warn("操作={} 方法={} 耗时={}ms 异常类型={}", operation.description(),
                    joinPoint.getSignature().toShortString(), elapsedMillis(start), failure.getClass().getSimpleName());
            throw failure;
        } finally {
            if (previous == null) {
                MDC.remove(TRACE_ID);
            } else {
                MDC.put(TRACE_ID, previous);
            }
        }
    }

    private long elapsedMillis(long start) {
        return TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
    }
}

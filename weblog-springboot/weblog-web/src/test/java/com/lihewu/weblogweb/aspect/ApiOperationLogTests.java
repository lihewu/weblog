package com.lihewu.weblogweb.aspect;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.lihewu.weblogmodulecommon.aspect.ApiOperationLog;
import com.lihewu.weblogmodulecommon.aspect.ApiOperationLogAspect;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;

import java.util.Map;

import static org.assertj.core.api.Assertions.*;

class ApiOperationLogTests {

    private final Logger logger = (Logger) LoggerFactory.getLogger(ApiOperationLogAspect.class);
    private final ListAppender<ILoggingEvent> events = new ListAppender<ILoggingEvent>() {
        @Override
        protected void append(ILoggingEvent event) {
            event.prepareForDeferredProcessing();
            super.append(event);
        }
    };
    private final Map<String, String> original = MDC.getCopyOfContextMap();
    private ExampleService service;

    @BeforeEach
    void setUp() {
        MDC.clear();
        MDC.put("outer", "kept");
        events.start();
        logger.addAppender(events);
        AspectJProxyFactory factory = new AspectJProxyFactory(new ExampleService());
        factory.addAspect(ApiOperationLogAspect.class);
        service = factory.getProxy();
    }

    @AfterEach
    void tearDown() {
        logger.detachAppender(events);
        events.stop();
        MDC.clear();
        if (original != null) {
            MDC.setContextMap(original);
        }
    }

    @Test
    void omitsInputAndOutputAndReleasesGeneratedTrace() {
        assertThat(service.execute("password-marker Cookie=cookie-marker")).isEqualTo("token-marker hash-marker");
        assertThat(event().getMDCPropertyMap().get("traceId")).isNotBlank();
        assertThat(MDC.get("traceId")).isNull();
    }

    @Test
    void exceptionIsRethrownWithoutLoggingItsMessageOrLeakingTrace() {
        assertThatThrownBy(() -> service.execute(null))
                .isInstanceOf(IllegalStateException.class).hasMessage("exception-marker");
        ILoggingEvent log = event();
        assertThat(log.getMDCPropertyMap().get("traceId")).isNotBlank();
        assertThat(log.getFormattedMessage()).contains("IllegalStateException");
        assertThat(MDC.get("traceId")).isNull();
    }

    @Test
    void preservesExistingTraceOnFailure() {
        MDC.put("traceId", "parent-trace");
        assertThatThrownBy(() -> service.execute(null)).isInstanceOf(IllegalStateException.class);
        assertThat(event().getMDCPropertyMap()).containsEntry("traceId", "parent-trace");
        assertThat(MDC.get("traceId")).isEqualTo("parent-trace");
    }

    private ILoggingEvent event() {
        assertThat(MDC.get("outer")).isEqualTo("kept");
        assertThat(events.list).hasSize(1);
        ILoggingEvent event = events.list.get(0);
        assertThat(event.getFormattedMessage()).contains("示例操作", "execute", "耗时").doesNotContain("-marker");
        assertThat(event.getThrowableProxy()).isNull();
        return event;
    }

    static class ExampleService {
        @ApiOperationLog(description = "示例操作")
        public String execute(String request) {
            if (request == null) {
                throw new IllegalStateException("exception-marker");
            }
            return "token-marker hash-marker";
        }
    }
}

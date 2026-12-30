package com.lihewu.weblogweb.config;

import com.lihewu.weblogmodulecommon.config.JacksonConfig;
import com.lihewu.weblogmodulecommon.utils.JsonUtil;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.json.JsonTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@JsonTest
@ActiveProfiles("test")
@Import(JacksonConfig.class)
class JacksonConfigTests {

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void serializesJavaTimeValuesAsFormattedStrings() throws Exception {
        JsonNode json = objectMapper.readTree(objectMapper.writeValueAsString(sample()));

        assertThat(json.get("dateTime").stringValue()).isEqualTo("2026-10-24 15:04:05");
        assertThat(json.get("date").stringValue()).isEqualTo("2026-10-24");
        assertThat(json.get("time").stringValue()).isEqualTo("15:04:05");
        assertThat(json.get("instant").stringValue()).isEqualTo("2026-10-24T07:04:05Z");
    }

    @Test
    void deserializesFormattedStringsIntoJavaTimeValues() throws Exception {
        DateTimePayload value = objectMapper.readValue("{"
                + "\"dateTime\":\"2026-10-24 15:04:05\","
                + "\"date\":\"2026-10-24\","
                + "\"time\":\"15:04:05\","
                + "\"instant\":\"2026-10-24T07:04:05Z\"}", DateTimePayload.class);

        DateTimePayload expected = sample();
        assertThat(value).usingRecursiveComparison().isEqualTo(expected);
    }

    @Test
    void preservesNullDateTimeFields() throws Exception {
        String json = objectMapper.writeValueAsString(new DateTimePayload());
        assertThat(objectMapper.readTree(json).get("dateTime").isNull()).isTrue();
        assertThat(objectMapper.readValue(json, DateTimePayload.class))
                .usingRecursiveComparison().isEqualTo(new DateTimePayload());
    }

    @Test
    void logJsonUsesTheSameDateTimeFormats() throws Exception {
        assertThat(objectMapper.readTree(JsonUtil.toJsonString(sample())))
                .isEqualTo(objectMapper.readTree(objectMapper.writeValueAsString(sample())));
    }

    @Test
    void keepsZeroSecondsAndTruncatesFractionalSeconds() {
        DateTimePayload value = sample();
        value.dateTime = LocalDateTime.of(2026, 10, 24, 15, 4);
        value.time = LocalTime.of(15, 4, 5, 999_999_999);

        JsonNode json = objectMapper.readTree(objectMapper.writeValueAsString(value));
        assertThat(json.get("dateTime").stringValue()).isEqualTo("2026-10-24 15:04:00");
        assertThat(json.get("time").stringValue()).isEqualTo("15:04:05");
        assertThat(objectMapper.readTree(JsonUtil.toJsonString(value))).isEqualTo(json);
    }

    @Test
    void rejectsMalformedDate() {
        assertThatThrownBy(() -> objectMapper.readValue("{\"date\":\"not-a-date\"}", DateTimePayload.class))
                .isInstanceOf(JacksonException.class);
    }

    @Test
    void serializationFailureDoesNotExposeObjectOrExceptionText() {
        Object value = new Object() {
            public String getValue() {
                throw new IllegalStateException("fixture-exception-secret");
            }

            @Override
            public String toString() {
                return "fixture-object-secret";
            }
        };

        assertThat(JsonUtil.toJsonString(value)).isEqualTo("null");
    }

    private DateTimePayload sample() {
        DateTimePayload value = new DateTimePayload();
        value.dateTime = LocalDateTime.of(2026, 10, 24, 15, 4, 5);
        value.date = LocalDate.of(2026, 10, 24);
        value.time = LocalTime.of(15, 4, 5);
        value.instant = Instant.parse("2026-10-24T07:04:05Z");
        return value;
    }

    public static class DateTimePayload {
        public LocalDateTime dateTime;
        public LocalDate date;
        public LocalTime time;
        public Instant instant;
    }
}

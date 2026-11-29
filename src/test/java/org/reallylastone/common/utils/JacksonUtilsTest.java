package org.reallylastone.common.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Map;

import org.junit.jupiter.api.Test;

import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

class JacksonUtilsTest {

    private final ObjectMapper objectMapper = JsonMapper.builder().build();
    private final JacksonUtils jacksonUtils = new JacksonUtils(objectMapper);

    @Test
    void readValue_parsesJsonIntoGivenClass() {
        Sample sample = jacksonUtils.readValue("{\"name\":\"foo\",\"value\":1}", Sample.class);

        assertEquals(new Sample("foo", 1), sample);
    }

    @Test
    void readValue_throwsIllegalArgumentException_whenJsonIsMalformed() {
        assertThrows(IllegalArgumentException.class,
                () -> jacksonUtils.readValue("{not valid json", Sample.class));
    }

    @Test
    void writeValueAsString_serializesObjectToJson() {
        String json = jacksonUtils.writeValueAsString(new Sample("foo", 1));

        assertEquals(new Sample("foo", 1), jacksonUtils.readValue(json, Sample.class));
    }

    @Test
    void writeValueAsString_throwsIllegalArgumentException_whenSerializationFails() {
        assertThrows(IllegalArgumentException.class,
                () -> jacksonUtils.writeValueAsString(new Broken()));
    }

    @Test
    void toMap_convertsObjectToAFlatMapOfItsProperties() {
        Map<String, Object> map = jacksonUtils.toMap(new Sample("foo", 1));

        assertEquals("foo", map.get("name"));
        assertEquals(1, map.get("value"));
    }

    public record Sample(String name, int value) {
    }

    public static class Broken {
        public String getValue() {
            throw new IllegalStateException("boom");
        }
    }
}

package ru.practicum.shareit.user.dto;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class UserDtoJsonTest {
    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void readsNameAndEmailFromJson() throws Exception {
        UserDto dto = mapper.readValue(
                "{\"name\":\"Owner\",\"email\":\"owner@mail.com\"}", UserDto.class);

        assertEquals("Owner", dto.getName());
        assertEquals("owner@mail.com", dto.getEmail());
    }
}
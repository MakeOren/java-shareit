package ru.practicum.shareit.user.dto;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.json.JsonTest;
import org.springframework.boot.test.json.JacksonTester;

import static org.assertj.core.api.Assertions.assertThat;

@JsonTest
class UserDtoJsonTest {
    @Autowired
    private JacksonTester<UserDto> json;

    @Test
    @DisplayName("Имя и email читаются из JSON, в том числе с русскими буквами")
    void readsNameAndEmailFromJson() throws Exception {
        UserDto dto = json.parseObject("{\"name\":\"Иван\",\"email\":\"ivan@mail.com\"}");

        assertThat(dto.getName()).isEqualTo("Иван");
        assertThat(dto.getEmail()).isEqualTo("ivan@mail.com");
    }
}
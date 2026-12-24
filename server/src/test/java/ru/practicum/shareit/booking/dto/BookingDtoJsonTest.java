package ru.practicum.shareit.booking.dto;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.json.JsonTest;
import org.springframework.boot.test.json.JacksonTester;
import org.springframework.boot.test.json.JsonContent;
import ru.practicum.shareit.booking.model.BookingStatus;
import ru.practicum.shareit.item.dto.ItemDto;
import ru.practicum.shareit.user.dto.UserDto;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@JsonTest
class BookingDtoJsonTest {
    @Autowired
    private JacksonTester<BookingDto> json;

    @Test
    @DisplayName("Даты пишутся в формате ISO, статус как строка, вложенные арендатор и вещь сохраняются")
    void writesDatesStatusAndNestedObjects() throws Exception {
        UserDto booker = new UserDto();
        booker.setId(2L);
        booker.setName("Арендатор");
        ItemDto item = new ItemDto();
        item.setId(1L);
        item.setName("Дрель");
        BookingDto dto = new BookingDto();
        dto.setId(7L);
        dto.setStart(LocalDateTime.of(2030, 1, 1, 10, 0, 0));
        dto.setEnd(LocalDateTime.of(2030, 1, 1, 11, 0, 0));
        dto.setStatus(BookingStatus.APPROVED);
        dto.setBooker(booker);
        dto.setItem(item);

        JsonContent<BookingDto> result = json.write(dto);

        assertThat(result).extractingJsonPathStringValue("$.start").isEqualTo("2030-01-01T10:00:00");
        assertThat(result).extractingJsonPathStringValue("$.end").isEqualTo("2030-01-01T11:00:00");
        assertThat(result).extractingJsonPathStringValue("$.status").isEqualTo("APPROVED");
        assertThat(result).extractingJsonPathStringValue("$.booker.name").isEqualTo("Арендатор");
        assertThat(result).extractingJsonPathStringValue("$.item.name").isEqualTo("Дрель");
    }
}
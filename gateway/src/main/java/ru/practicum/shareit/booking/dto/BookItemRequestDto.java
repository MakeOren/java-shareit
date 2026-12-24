package ru.practicum.shareit.booking.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public class BookItemRequestDto {
    @NotNull(message = "Нужно указать вещь")
    private Long itemId;

    @NotNull(message = "Нужно указать начало бронирования")
    @FutureOrPresent(message = "Начало бронирования не может быть в прошлом")
    private LocalDateTime start;

    @NotNull(message = "Нужно указать конец бронирования")
    @Future(message = "Конец бронирования должен быть в будущем")
    private LocalDateTime end;

    @JsonIgnore
    @AssertTrue(message = "Конец бронирования должен быть позже начала")
    public boolean isEndAfterStart() {
        return start == null || end == null || end.isAfter(start);
    }
}
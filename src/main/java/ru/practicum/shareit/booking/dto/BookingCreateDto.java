package ru.practicum.shareit.booking.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class BookingCreateDto {
    @NotNull(message = "Нужно указать вещь")
    private Long itemId;

    @NotNull(message = "Нужно указать начало бронирования")
    @FutureOrPresent(message = "Начало бронирования не может быть в прошлом")
    private LocalDateTime start;

    @NotNull(message = "Нужно указать конец бронирования")
    @Future(message = "Конец бронирования должен быть в будущем")
    private LocalDateTime end;
}

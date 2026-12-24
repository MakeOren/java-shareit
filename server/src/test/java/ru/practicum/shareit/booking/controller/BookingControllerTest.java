package ru.practicum.shareit.booking.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import ru.practicum.shareit.booking.dto.BookingDto;
import ru.practicum.shareit.booking.dto.BookingState;
import ru.practicum.shareit.booking.model.BookingStatus;
import ru.practicum.shareit.booking.service.BookingService;
import ru.practicum.shareit.exception.ForbiddenException;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BookingController.class)
class BookingControllerTest {
    private static final String USER_HEADER = "X-Sharer-User-Id";
    private static final String BODY =
            "{\"itemId\":1,\"start\":\"2030-01-01T10:00:00\",\"end\":\"2030-01-01T11:00:00\"}";

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private BookingService bookingService;

    @Test
    void createReturnsBooking() throws Exception {
        when(bookingService.create(eq(2L), any())).thenReturn(bookingDto());

        mockMvc.perform(post("/bookings").header(USER_HEADER, 2)
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.status").value("WAITING"));
    }

    @Test
    void createRejectsMissingUserHeader() throws Exception {
        mockMvc.perform(post("/bookings").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(bookingService);
    }

    @Test
    void approveReturnsBooking() throws Exception {
        when(bookingService.approve(1L, 7L, true)).thenReturn(bookingDto());

        mockMvc.perform(patch("/bookings/7").header(USER_HEADER, 1).param("approved", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7));
    }

    @Test
    void approveReturnsForbiddenForNonOwner() throws Exception {
        when(bookingService.approve(2L, 7L, true)).thenThrow(new ForbiddenException("Только владелец"));

        mockMvc.perform(patch("/bookings/7").header(USER_HEADER, 2).param("approved", "true"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("Только владелец"));
    }

    @Test
    void getByIdReturnsBooking() throws Exception {
        when(bookingService.getById(2L, 7L)).thenReturn(bookingDto());

        mockMvc.perform(get("/bookings/7").header(USER_HEADER, 2))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7));
    }

    @Test
    void getByBookerUsesAllStateByDefault() throws Exception {
        when(bookingService.getByBooker(2L, BookingState.ALL)).thenReturn(List.of(bookingDto()));

        mockMvc.perform(get("/bookings").header(USER_HEADER, 2))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(7));
    }

    @Test
    void getByOwnerPassesState() throws Exception {
        when(bookingService.getByOwner(1L, BookingState.PAST)).thenReturn(List.of(bookingDto()));

        mockMvc.perform(get("/bookings/owner").header(USER_HEADER, 1).param("state", "past"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(7));
    }

    @Test
    void getByBookerRejectsUnknownState() throws Exception {
        mockMvc.perform(get("/bookings").header(USER_HEADER, 2).param("state", "UNSUPPORTED_STATUS"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Unknown state: UNSUPPORTED_STATUS"));
    }

    private BookingDto bookingDto() {
        BookingDto dto = new BookingDto();
        dto.setId(7L);
        dto.setStatus(BookingStatus.WAITING);
        return dto;
    }
}
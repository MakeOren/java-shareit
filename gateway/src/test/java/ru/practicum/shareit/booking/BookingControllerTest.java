package ru.practicum.shareit.booking;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BookingController.class)
class BookingControllerTest {
    private static final String USER_HEADER = "X-Sharer-User-Id";

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private BookingClient bookingClient;

    @Test
    @DisplayName("Корректная бронь передаётся серверу")
    void validBookingIsForwardedToServer() throws Exception {
        ResponseEntity<Object> serverResponse = ResponseEntity.ok(Map.of("id", 1));
        when(bookingClient.bookItem(eq(2L), any())).thenReturn(serverResponse);

        mockMvc.perform(post("/bookings").header(USER_HEADER, 2)
                        .contentType(MediaType.APPLICATION_JSON).content(body(1, 2)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    @DisplayName("Бронь с концом раньше начала или началом в прошлом не доходит до сервера")
    void invalidDatesAreRejectedWithoutCallingServer() throws Exception {
        mockMvc.perform(post("/bookings").header(USER_HEADER, 2)
                        .contentType(MediaType.APPLICATION_JSON).content(body(2, 1)))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/bookings").header(USER_HEADER, 2)
                        .contentType(MediaType.APPLICATION_JSON).content(body(-1, 1)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(bookingClient);
    }

    @Test
    @DisplayName("Неизвестное состояние в списке броней даёт 400 с понятным текстом")
    void unknownStateIsRejectedWithoutCallingServer() throws Exception {
        mockMvc.perform(get("/bookings").header(USER_HEADER, 2).param("state", "UNKNOWN"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Unknown state: UNKNOWN"));

        verifyNoInteractions(bookingClient);
    }

    private String body(int startDays, int endDays) {
        LocalDateTime now = LocalDateTime.now().withNano(0);
        return "{\"itemId\":1,\"start\":\"" + now.plusDays(startDays)
                + "\",\"end\":\"" + now.plusDays(endDays) + "\"}";
    }
}
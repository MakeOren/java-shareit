package ru.practicum.shareit.request.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.request.dto.ItemRequestDto;
import ru.practicum.shareit.request.service.ItemRequestService;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ItemRequestController.class)
class ItemRequestControllerTest {
    private static final String USER_HEADER = "X-Sharer-User-Id";

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ItemRequestService requestService;

    @Test
    void createReturnsCreatedRequest() throws Exception {
        when(requestService.create(eq(1L), any())).thenReturn(requestDto(10L, "Нужна дрель"));

        mockMvc.perform(post("/requests")
                        .header(USER_HEADER, 1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"Нужна дрель\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.description").value("Нужна дрель"));
    }

    @Test
    void createRejectsMissingUserHeader() throws Exception {
        mockMvc.perform(post("/requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"Нужна дрель\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getOwnReturnsList() throws Exception {
        when(requestService.getOwn(1L)).thenReturn(List.of(requestDto(10L, "Нужна дрель")));

        mockMvc.perform(get("/requests").header(USER_HEADER, 1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(10));
    }

    @Test
    void getAllOthersUsesAllPath() throws Exception {
        when(requestService.getAllOthers(1L)).thenReturn(List.of());

        mockMvc.perform(get("/requests/all").header(USER_HEADER, 1))
                .andExpect(status().isOk());

        verify(requestService).getAllOthers(1L);
    }

    @Test
    void getByIdReturnsNotFoundForUnknownRequest() throws Exception {
        when(requestService.getById(1L, 99L)).thenThrow(new NotFoundException("Запрос не найден: 99"));

        mockMvc.perform(get("/requests/99").header(USER_HEADER, 1))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Запрос не найден: 99"));
    }

    private ItemRequestDto requestDto(Long id, String description) {
        ItemRequestDto dto = new ItemRequestDto();
        dto.setId(id);
        dto.setDescription(description);
        dto.setCreated(LocalDateTime.of(2026, 12, 16, 10, 0));
        dto.setItems(List.of());
        return dto;
    }
}
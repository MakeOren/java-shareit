package ru.practicum.shareit.item.controller;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import ru.practicum.shareit.item.dto.CommentDto;
import ru.practicum.shareit.item.dto.ItemDetailsDto;
import ru.practicum.shareit.item.dto.ItemDto;
import ru.practicum.shareit.item.service.ItemService;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ItemController.class)
class ItemControllerTest {
    private static final String USER_HEADER = "X-Sharer-User-Id";
    private static final String ITEM_BODY =
            "{\"name\":\"Дрель\",\"description\":\"Мощная дрель\",\"available\":true,\"requestId\":5}";

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ItemService itemService;

    @Test
    @DisplayName("POST /items создаёт вещь и возвращает её вместе с requestId")
    void createReturnsItem() throws Exception {
        when(itemService.create(eq(1L), any())).thenReturn(itemDto());

        mockMvc.perform(post("/items").header(USER_HEADER, 1)
                        .contentType(MediaType.APPLICATION_JSON).content(ITEM_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.requestId").value(5));
    }

    @Test
    @DisplayName("PATCH /items/{id} обновляет вещь")
    void updateReturnsItem() throws Exception {
        when(itemService.update(eq(1L), eq(10L), any())).thenReturn(itemDto());

        mockMvc.perform(patch("/items/10").header(USER_HEADER, 1)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Дрель\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Дрель"));
    }

    @Test
    @DisplayName("GET /items/{id} работает с заголовком пользователя и без него")
    void getByIdWorksWithAndWithoutUserHeader() throws Exception {
        when(itemService.getById(any(), eq(10L))).thenReturn(detailsDto());

        mockMvc.perform(get("/items/10").header(USER_HEADER, 1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10));
        mockMvc.perform(get("/items/10"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("GET /items возвращает вещи владельца")
    void getByOwnerReturnsList() throws Exception {
        when(itemService.getByOwner(1L)).thenReturn(List.of(detailsDto()));

        mockMvc.perform(get("/items").header(USER_HEADER, 1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Дрель"));
    }

    @Test
    @DisplayName("GET /items/search ищет вещи по тексту")
    void searchReturnsList() throws Exception {
        when(itemService.search("дрель")).thenReturn(List.of(itemDto()));

        mockMvc.perform(get("/items/search").param("text", "дрель"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(10));
    }

    @Test
    @DisplayName("POST /items/{id}/comment добавляет комментарий")
    void addCommentReturnsComment() throws Exception {
        CommentDto comment = new CommentDto();
        comment.setId(3L);
        comment.setText("Отличная дрель");
        comment.setAuthorName("Арендатор");
        when(itemService.addComment(eq(2L), eq(10L), any())).thenReturn(comment);

        mockMvc.perform(post("/items/10/comment").header(USER_HEADER, 2)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"text\":\"Отличная дрель\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authorName").value("Арендатор"));
    }

    private ItemDto itemDto() {
        ItemDto dto = new ItemDto();
        dto.setId(10L);
        dto.setName("Дрель");
        dto.setDescription("Мощная дрель");
        dto.setAvailable(true);
        dto.setRequestId(5L);
        return dto;
    }

    private ItemDetailsDto detailsDto() {
        ItemDetailsDto dto = new ItemDetailsDto();
        dto.setId(10L);
        dto.setName("Дрель");
        dto.setDescription("Мощная дрель");
        dto.setAvailable(true);
        dto.setComments(List.of());
        return dto;
    }
}
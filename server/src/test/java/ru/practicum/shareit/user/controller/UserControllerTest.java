package ru.practicum.shareit.user.controller;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import ru.practicum.shareit.exception.ConflictException;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.user.dto.UserDto;
import ru.practicum.shareit.user.service.UserService;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UserController.class)
class UserControllerTest {
    private static final String BODY = "{\"name\":\"Иван\",\"email\":\"ivan@mail.com\"}";

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private UserService userService;

    @Test
    @DisplayName("POST /users создаёт пользователя")
    void createReturnsUser() throws Exception {
        when(userService.create(any())).thenReturn(userDto());

        mockMvc.perform(post("/users").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.email").value("ivan@mail.com"));
    }

    @Test
    @DisplayName("POST /users с занятым email возвращает 409")
    void createReturnsConflictForDuplicateEmail() throws Exception {
        when(userService.create(any())).thenThrow(new ConflictException("Email уже используется"));

        mockMvc.perform(post("/users").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("Email уже используется"));
    }

    @Test
    @DisplayName("PATCH /users/{id} обновляет пользователя")
    void updateReturnsUser() throws Exception {
        when(userService.update(eq(1L), any())).thenReturn(userDto());

        mockMvc.perform(patch("/users/1").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Иван"));
    }

    @Test
    @DisplayName("GET /users/{id} возвращает пользователя, а для неизвестного id даёт 404")
    void getByIdReturnsUserOrNotFound() throws Exception {
        when(userService.getById(1L)).thenReturn(userDto());
        when(userService.getById(99L)).thenThrow(new NotFoundException("Пользователь не найден: 99"));

        mockMvc.perform(get("/users/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
        mockMvc.perform(get("/users/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Пользователь не найден: 99"));
    }

    @Test
    @DisplayName("GET /users возвращает список пользователей")
    void getAllReturnsList() throws Exception {
        when(userService.getAll()).thenReturn(List.of(userDto()));

        mockMvc.perform(get("/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1));
    }

    @Test
    @DisplayName("DELETE /users/{id} вызывает удаление в сервисе")
    void deleteCallsService() throws Exception {
        mockMvc.perform(delete("/users/1"))
                .andExpect(status().isOk());

        verify(userService).delete(1L);
    }

    @Test
    @DisplayName("Битый JSON и нечисловой id дают 400, непредвиденная ошибка даёт 500")
    void badInputAndUnexpectedErrorsAreHandled() throws Exception {
        when(userService.getAll()).thenThrow(new IllegalStateException("сбой"));

        mockMvc.perform(post("/users").contentType(MediaType.APPLICATION_JSON).content("{bad"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/users/abc"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/users"))
                .andExpect(status().isInternalServerError());
    }

    private UserDto userDto() {
        UserDto dto = new UserDto();
        dto.setId(1L);
        dto.setName("Иван");
        dto.setEmail("ivan@mail.com");
        return dto;
    }
}
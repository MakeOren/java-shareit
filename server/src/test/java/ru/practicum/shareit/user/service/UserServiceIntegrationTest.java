package ru.practicum.shareit.user.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.shareit.exception.ConflictException;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.user.dto.UserDto;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class UserServiceIntegrationTest {
    @Autowired
    private UserService userService;

    @Test
    @DisplayName("Создание сохраняет пользователя, а повторный email в любом регистре даёт конфликт")
    void createSavesUserAndRejectsDuplicateEmail() {
        UserDto result = userService.create(userDto("Иван", "ivan@mail.com"));

        assertNotNull(result.getId());
        assertEquals("Иван", result.getName());
        assertEquals("ivan@mail.com", result.getEmail());
        assertThrows(ConflictException.class,
                () -> userService.create(userDto("Другой", "IVAN@mail.com")));
    }

    @Test
    @DisplayName("Обновление меняет только переданные непустые поля")
    void updateChangesOnlyProvidedFields() {
        Long id = userService.create(userDto("Иван", "ivan@mail.com")).getId();

        UserDto onlyName = new UserDto();
        onlyName.setName("Пётр");
        UserDto afterName = userService.update(id, onlyName);
        assertEquals("Пётр", afterName.getName());
        assertEquals("ivan@mail.com", afterName.getEmail());

        UserDto afterBlanks = userService.update(id, userDto("  ", " "));
        assertEquals("Пётр", afterBlanks.getName());
        assertEquals("ivan@mail.com", afterBlanks.getEmail());

        UserDto newEmail = new UserDto();
        newEmail.setEmail("petr@mail.com");
        assertEquals("petr@mail.com", userService.update(id, newEmail).getEmail());

        assertEquals("petr@mail.com", userService.update(id, newEmail).getEmail());
    }

    @Test
    @DisplayName("Обновление отклоняется для чужого email и неизвестного пользователя")
    void updateRejectsInvalidRequests() {
        userService.create(userDto("Иван", "ivan@mail.com"));
        Long secondId = userService.create(userDto("Пётр", "petr@mail.com")).getId();
        UserDto patch = new UserDto();
        patch.setEmail("ivan@mail.com");

        assertThrows(ConflictException.class, () -> userService.update(secondId, patch));
        assertThrows(NotFoundException.class, () -> userService.update(9999L, new UserDto()));
    }

    @Test
    @DisplayName("Список содержит созданных пользователей, удалённый пользователь не находится")
    void getAllAndDeleteWork() {
        Long firstId = userService.create(userDto("Иван", "ivan@mail.com")).getId();
        Long secondId = userService.create(userDto("Пётр", "petr@mail.com")).getId();

        List<Long> ids = userService.getAll().stream().map(UserDto::getId).toList();
        assertTrue(ids.containsAll(List.of(firstId, secondId)));
        assertEquals("Иван", userService.getById(firstId).getName());

        userService.delete(firstId);

        assertThrows(NotFoundException.class, () -> userService.getById(firstId));
        assertThrows(NotFoundException.class, () -> userService.getById(9999L));
    }

    private UserDto userDto(String name, String email) {
        UserDto dto = new UserDto();
        dto.setName(name);
        dto.setEmail(email);
        return dto;
    }
}
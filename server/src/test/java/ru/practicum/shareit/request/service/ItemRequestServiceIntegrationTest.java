package ru.practicum.shareit.request.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.item.dto.ItemDto;
import ru.practicum.shareit.item.service.ItemService;
import ru.practicum.shareit.request.dto.ItemRequestCreateDto;
import ru.practicum.shareit.request.dto.ItemRequestDto;
import ru.practicum.shareit.request.model.ItemRequest;
import ru.practicum.shareit.request.repository.ItemRequestRepository;
import ru.practicum.shareit.user.model.User;
import ru.practicum.shareit.user.repository.UserRepository;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ItemRequestServiceIntegrationTest {
    @Autowired
    private ItemRequestService requestService;
    @Autowired
    private ItemService itemService;
    @Autowired
    private ItemRequestRepository requestRepository;
    @Autowired
    private UserRepository userRepository;

    private User requestor;
    private User owner;

    @BeforeEach
    void setUp() {
        requestor = userRepository.save(new User(null, "Автор запроса", "requestor@mail.com"));
        owner = userRepository.save(new User(null, "Владелец", "owner@mail.com"));
    }

    @Test
    void createSavesRequestWithoutAnswers() {
        ItemRequestCreateDto dto = new ItemRequestCreateDto();
        dto.setDescription("Нужна дрель");

        ItemRequestDto result = requestService.create(requestor.getId(), dto);

        assertNotNull(result.getId());
        assertNotNull(result.getCreated());
        assertEquals("Нужна дрель", result.getDescription());
        assertTrue(result.getItems().isEmpty());
    }

    @Test
    void createThrowsNotFoundForUnknownUser() {
        assertThrows(NotFoundException.class,
                () -> requestService.create(9999L, new ItemRequestCreateDto()));
    }

    @Test
    void getOwnReturnsNewestFirstWithAnswers() {
        ItemRequest older = saveRequest(requestor, "Нужна дрель", LocalDateTime.now().minusHours(2));
        ItemRequest newer = saveRequest(requestor, "Нужна лестница", LocalDateTime.now().minusHours(1));
        ItemDto created = itemService.create(owner.getId(), answerDto(older.getId()));

        List<ItemRequestDto> result = requestService.getOwn(requestor.getId());

        assertEquals(2, result.size());
        assertEquals(newer.getId(), result.get(0).getId());
        assertTrue(result.get(0).getItems().isEmpty());
        assertEquals(older.getId(), result.get(1).getId());
        assertEquals(1, result.get(1).getItems().size());
        assertEquals(created.getId(), result.get(1).getItems().get(0).getItemId());
        assertEquals(owner.getId(), result.get(1).getItems().get(0).getOwnerId());
    }

    @Test
    void getOwnReturnsEmptyListWithoutRequests() {
        assertTrue(requestService.getOwn(requestor.getId()).isEmpty());
    }

    @Test
    void getOwnThrowsNotFoundForUnknownUser() {
        assertThrows(NotFoundException.class, () -> requestService.getOwn(9999L));
    }

    @Test
    void getAllOthersExcludesOwnRequests() {
        saveRequest(requestor, "Запрос первого", LocalDateTime.now().minusHours(1));
        ItemRequest foreign = saveRequest(owner, "Запрос второго", LocalDateTime.now().minusMinutes(30));

        List<ItemRequestDto> result = requestService.getAllOthers(requestor.getId());

        assertEquals(1, result.size());
        assertEquals(foreign.getId(), result.get(0).getId());
    }

    @Test
    void getByIdReturnsRequestWithAnswersForAnyUser() {
        ItemRequest request = saveRequest(requestor, "Нужна дрель", LocalDateTime.now().minusHours(1));
        itemService.create(owner.getId(), answerDto(request.getId()));

        ItemRequestDto result = requestService.getById(owner.getId(), request.getId());

        assertEquals(request.getId(), result.getId());
        assertEquals(1, result.getItems().size());
    }

    @Test
    void getByIdThrowsNotFoundForUnknownRequestOrUser() {
        ItemRequest request = saveRequest(requestor, "Нужна дрель", LocalDateTime.now().minusHours(1));

        assertThrows(NotFoundException.class, () -> requestService.getById(requestor.getId(), 9999L));
        assertThrows(NotFoundException.class, () -> requestService.getById(9999L, request.getId()));
    }

    private ItemRequest saveRequest(User author, String description, LocalDateTime created) {
        ItemRequest request = new ItemRequest();
        request.setDescription(description);
        request.setRequestor(author);
        request.setCreated(created);
        return requestRepository.save(request);
    }

    private ItemDto answerDto(Long requestId) {
        ItemDto dto = new ItemDto();
        dto.setName("Дрель");
        dto.setDescription("Мощная дрель");
        dto.setAvailable(true);
        dto.setRequestId(requestId);
        return dto;
    }
}
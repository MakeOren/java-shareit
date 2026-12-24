package ru.practicum.shareit.item.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.shareit.booking.model.Booking;
import ru.practicum.shareit.booking.model.BookingStatus;
import ru.practicum.shareit.booking.repository.BookingRepository;
import ru.practicum.shareit.exception.BadRequestException;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.item.dto.CommentDto;
import ru.practicum.shareit.item.dto.ItemDetailsDto;
import ru.practicum.shareit.item.dto.ItemDto;
import ru.practicum.shareit.item.model.Comment;
import ru.practicum.shareit.item.model.Item;
import ru.practicum.shareit.item.repository.CommentRepository;
import ru.practicum.shareit.item.repository.ItemRepository;
import ru.practicum.shareit.request.model.ItemRequest;
import ru.practicum.shareit.request.repository.ItemRequestRepository;
import ru.practicum.shareit.user.model.User;
import ru.practicum.shareit.user.repository.UserRepository;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ItemServiceIntegrationTest {
    @Autowired
    private ItemService itemService;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private ItemRepository itemRepository;
    @Autowired
    private BookingRepository bookingRepository;
    @Autowired
    private CommentRepository commentRepository;
    @Autowired
    private ItemRequestRepository requestRepository;

    private User owner;
    private User booker;

    @BeforeEach
    void setUp() {
        owner = userRepository.save(new User(null, "Владелец", "owner@mail.com"));
        booker = userRepository.save(new User(null, "Арендатор", "booker@mail.com"));
    }

    @Test
    @DisplayName("Создание сохраняет вещь для владельца, с привязкой к запросу и без неё")
    void createSavesItemWithAndWithoutRequest() {
        ItemRequest request = new ItemRequest();
        request.setDescription("Нужна дрель");
        request.setRequestor(booker);
        request.setCreated(LocalDateTime.now());
        ItemRequest savedRequest = requestRepository.save(request);
        ItemDto withRequest = itemDto("Дрель");
        withRequest.setRequestId(savedRequest.getId());

        ItemDto plain = itemService.create(owner.getId(), itemDto("Молоток"));
        ItemDto answer = itemService.create(owner.getId(), withRequest);

        assertNotNull(plain.getId());
        assertNull(plain.getRequestId());
        assertEquals(savedRequest.getId(), answer.getRequestId());
    }

    @Test
    @DisplayName("Создание отклоняется для неизвестного владельца и неизвестного запроса")
    void createRejectsUnknownOwnerAndRequest() {
        ItemDto withUnknownRequest = itemDto("Дрель");
        withUnknownRequest.setRequestId(9999L);

        assertThrows(NotFoundException.class, () -> itemService.create(9999L, itemDto("Дрель")));
        assertThrows(NotFoundException.class, () -> itemService.create(owner.getId(), withUnknownRequest));
    }

    @Test
    @DisplayName("Обновление меняет переданные поля и игнорирует пустые")
    void updateChangesProvidedFieldsAndIgnoresBlank() {
        Item item = saveItem("Дрель", true);
        ItemDto patch = new ItemDto();
        patch.setName("Молоток");
        patch.setDescription("Тяжёлый молоток");
        patch.setAvailable(false);

        ItemDto changed = itemService.update(owner.getId(), item.getId(), patch);

        assertEquals("Молоток", changed.getName());
        assertEquals("Тяжёлый молоток", changed.getDescription());
        assertFalse(changed.getAvailable());

        ItemDto blank = new ItemDto();
        blank.setName("  ");
        blank.setDescription("");

        ItemDto unchanged = itemService.update(owner.getId(), item.getId(), blank);

        assertEquals("Молоток", unchanged.getName());
        assertEquals("Тяжёлый молоток", unchanged.getDescription());
        assertFalse(unchanged.getAvailable());
    }

    @Test
    @DisplayName("Обновление отклоняется для не владельца и неизвестной вещи")
    void updateRejectsNonOwnerAndUnknownItem() {
        Item item = saveItem("Дрель", true);

        assertThrows(NotFoundException.class,
                () -> itemService.update(booker.getId(), item.getId(), new ItemDto()));
        assertThrows(NotFoundException.class,
                () -> itemService.update(owner.getId(), 9999L, new ItemDto()));
    }

    @Test
    @DisplayName("Последняя и следующая брони видны только владельцу, комментарии видны всем")
    void getByIdShowsBookingsOnlyToOwner() {
        Item item = saveItem("Дрель", true);
        Booking past = saveBooking(item, -3, -2, BookingStatus.APPROVED);
        saveBooking(item, -1, 0, BookingStatus.REJECTED);
        Booking future = saveBooking(item, 2, 3, BookingStatus.APPROVED);
        saveBooking(item, 1, 2, BookingStatus.WAITING);
        saveComment(item, "Отличная дрель");

        ItemDetailsDto forOwner = itemService.getById(owner.getId(), item.getId());
        ItemDetailsDto forBooker = itemService.getById(booker.getId(), item.getId());
        ItemDetailsDto forAnonymous = itemService.getById(null, item.getId());

        assertEquals(past.getId(), forOwner.getLastBooking().getId());
        assertEquals(future.getId(), forOwner.getNextBooking().getId());
        assertNull(forBooker.getLastBooking());
        assertNull(forBooker.getNextBooking());
        assertNull(forAnonymous.getLastBooking());
        assertEquals(1, forBooker.getComments().size());
        assertEquals("Отличная дрель", forBooker.getComments().get(0).getText());
        assertEquals("Арендатор", forBooker.getComments().get(0).getAuthorName());
        assertThrows(NotFoundException.class, () -> itemService.getById(owner.getId(), 9999L));
    }

    @Test
    @DisplayName("Список вещей владельца содержит брони и комментарии, у пользователя без вещей он пуст")
    void getByOwnerReturnsItemsWithBookingsAndComments() {
        Item withData = saveItem("Дрель", true);
        Item plain = saveItem("Молоток", true);
        Booking past = saveBooking(withData, -3, -2, BookingStatus.APPROVED);
        saveComment(withData, "Отличная дрель");

        List<ItemDetailsDto> result = itemService.getByOwner(owner.getId());

        assertEquals(2, result.size());
        ItemDetailsDto first = findById(result, withData.getId());
        ItemDetailsDto second = findById(result, plain.getId());
        assertEquals(past.getId(), first.getLastBooking().getId());
        assertEquals(1, first.getComments().size());
        assertNull(second.getLastBooking());
        assertTrue(second.getComments().isEmpty());
        assertTrue(itemService.getByOwner(booker.getId()).isEmpty());
    }

    @Test
    @DisplayName("Поиск находит только доступные вещи без учёта регистра, пустой текст даёт пустой список")
    void searchFindsOnlyAvailableItems() {
        saveItem("Дрель", true);
        saveItem("Дрель старая", false);
        saveItem("Молоток", true);

        List<ItemDto> result = itemService.search("дРеЛь");

        assertEquals(1, result.size());
        assertEquals("Дрель", result.get(0).getName());
        assertTrue(itemService.search("  ").isEmpty());
        assertTrue(itemService.search(null).isEmpty());
    }

    @Test
    @DisplayName("Комментарий можно оставить только после завершённой аренды")
    void addCommentWorksOnlyAfterFinishedRent() {
        Item item = saveItem("Дрель", true);
        CommentDto dto = new CommentDto();
        dto.setText("Спасибо");
        saveBooking(item, 1, 2, BookingStatus.APPROVED);

        assertThrows(BadRequestException.class,
                () -> itemService.addComment(booker.getId(), item.getId(), dto));

        saveBooking(item, -3, -2, BookingStatus.APPROVED);
        CommentDto result = itemService.addComment(booker.getId(), item.getId(), dto);

        assertEquals("Спасибо", result.getText());
        assertEquals("Арендатор", result.getAuthorName());
        assertNotNull(result.getCreated());
        assertThrows(NotFoundException.class, () -> itemService.addComment(9999L, item.getId(), dto));
        assertThrows(NotFoundException.class, () -> itemService.addComment(booker.getId(), 9999L, dto));
    }

    private ItemDto itemDto(String name) {
        ItemDto dto = new ItemDto();
        dto.setName(name);
        dto.setDescription(name + ", описание");
        dto.setAvailable(true);
        return dto;
    }

    private Item saveItem(String name, boolean available) {
        Item item = new Item();
        item.setName(name);
        item.setDescription(name + ", описание");
        item.setAvailable(available);
        item.setOwner(owner);
        return itemRepository.save(item);
    }

    private Booking saveBooking(Item item, int startDays, int endDays, BookingStatus status) {
        LocalDateTime now = LocalDateTime.now();
        Booking booking = new Booking();
        booking.setStart(now.plusDays(startDays));
        booking.setEnd(now.plusDays(endDays));
        booking.setItem(item);
        booking.setBooker(booker);
        booking.setStatus(status);
        return bookingRepository.save(booking);
    }

    private Comment saveComment(Item item, String text) {
        Comment comment = new Comment();
        comment.setText(text);
        comment.setItem(item);
        comment.setAuthor(booker);
        comment.setCreated(LocalDateTime.now());
        return commentRepository.save(comment);
    }

    private ItemDetailsDto findById(List<ItemDetailsDto> items, Long id) {
        return items.stream().filter(item -> item.getId().equals(id)).findFirst().orElseThrow();
    }
}
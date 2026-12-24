package ru.practicum.shareit.booking.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.shareit.booking.dto.BookingCreateDto;
import ru.practicum.shareit.booking.dto.BookingDto;
import ru.practicum.shareit.booking.dto.BookingState;
import ru.practicum.shareit.booking.model.Booking;
import ru.practicum.shareit.booking.model.BookingStatus;
import ru.practicum.shareit.booking.repository.BookingRepository;
import ru.practicum.shareit.exception.BadRequestException;
import ru.practicum.shareit.exception.ForbiddenException;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.item.model.Item;
import ru.practicum.shareit.item.repository.ItemRepository;
import ru.practicum.shareit.user.model.User;
import ru.practicum.shareit.user.repository.UserRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class BookingServiceIntegrationTest {
    private static final Map<BookingState, Integer> EXPECTED_SIZES = Map.of(
            BookingState.ALL, 4,
            BookingState.CURRENT, 1,
            BookingState.PAST, 1,
            BookingState.FUTURE, 2,
            BookingState.WAITING, 1,
            BookingState.REJECTED, 1);

    @Autowired
    private BookingService bookingService;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private ItemRepository itemRepository;
    @Autowired
    private BookingRepository bookingRepository;

    private User owner;
    private User booker;
    private Item item;
    private Booking past;
    private Booking future;
    private Booking rejected;

    @BeforeEach
    void setUp() {
        LocalDateTime now = LocalDateTime.now();
        owner = userRepository.save(new User(null, "Владелец", "owner@mail.com"));
        booker = userRepository.save(new User(null, "Арендатор", "booker@mail.com"));
        item = new Item();
        item.setName("Дрель");
        item.setDescription("Мощная дрель");
        item.setAvailable(true);
        item.setOwner(owner);
        item = itemRepository.save(item);

        past = saveBooking(now.minusDays(3), now.minusDays(2), BookingStatus.APPROVED);
        saveBooking(now.minusHours(1), now.plusHours(1), BookingStatus.APPROVED);
        future = saveBooking(now.plusDays(1), now.plusDays(2), BookingStatus.WAITING);
        rejected = saveBooking(now.plusDays(3), now.plusDays(4), BookingStatus.REJECTED);
    }

    @Test
    @DisplayName("Создание брони сохраняет её в статусе ожидания")
    void createSavesWaitingBooking() {
        BookingDto result = bookingService.create(booker.getId(), createDto(item.getId(), 5, 6));

        assertEquals(BookingStatus.WAITING, result.getStatus());
        assertEquals(booker.getId(), result.getBooker().getId());
        assertEquals(item.getId(), result.getItem().getId());
    }

    @Test
    @DisplayName("Создание брони отклоняется для своей вещи, неверных дат и неизвестных id")
    void createRejectsInvalidRequests() {
        assertThrows(NotFoundException.class,
                () -> bookingService.create(owner.getId(), createDto(item.getId(), 5, 6)));
        assertThrows(BadRequestException.class,
                () -> bookingService.create(booker.getId(), createDto(item.getId(), 6, 5)));
        assertThrows(NotFoundException.class,
                () -> bookingService.create(booker.getId(), createDto(9999L, 5, 6)));
        assertThrows(NotFoundException.class,
                () -> bookingService.create(9999L, createDto(item.getId(), 5, 6)));
    }

    @Test
    @DisplayName("Создание брони отклоняется для недоступной вещи")
    void createRejectsUnavailableItem() {
        item.setAvailable(false);
        itemRepository.save(item);

        assertThrows(BadRequestException.class,
                () -> bookingService.create(booker.getId(), createDto(item.getId(), 5, 6)));
    }

    @Test
    @DisplayName("Владелец может подтвердить и отклонить бронь")
    void approveSetsApprovedAndRejectedStatus() {
        Booking another = saveBooking(LocalDateTime.now().plusDays(7), LocalDateTime.now().plusDays(8),
                BookingStatus.WAITING);

        BookingDto approved = bookingService.approve(owner.getId(), future.getId(), true);
        BookingDto declined = bookingService.approve(owner.getId(), another.getId(), false);

        assertEquals(BookingStatus.APPROVED, approved.getStatus());
        assertEquals(BookingStatus.REJECTED, declined.getStatus());
    }

    @Test
    @DisplayName("Подтверждение отклоняется для не владельца, уже решённой и несуществующей брони")
    void approveRejectsInvalidRequests() {
        assertThrows(ForbiddenException.class,
                () -> bookingService.approve(booker.getId(), future.getId(), true));
        assertThrows(BadRequestException.class,
                () -> bookingService.approve(owner.getId(), past.getId(), true));
        assertThrows(NotFoundException.class,
                () -> bookingService.approve(owner.getId(), 9999L, true));
    }

    @Test
    @DisplayName("Бронь видна арендатору и владельцу, но не постороннему")
    void getByIdIsAvailableForBookerAndOwnerOnly() {
        User stranger = userRepository.save(new User(null, "Посторонний", "stranger@mail.com"));

        assertEquals(past.getId(), bookingService.getById(booker.getId(), past.getId()).getId());
        assertEquals(past.getId(), bookingService.getById(owner.getId(), past.getId()).getId());
        assertThrows(NotFoundException.class, () -> bookingService.getById(stranger.getId(), past.getId()));
        assertThrows(NotFoundException.class, () -> bookingService.getById(booker.getId(), 9999L));
    }

    @Test
    @DisplayName("Списки арендатора и владельца фильтруются по состоянию и идут от новых к старым")
    void listsFilterByStateAndSortNewestFirst() {
        for (Map.Entry<BookingState, Integer> entry : EXPECTED_SIZES.entrySet()) {
            BookingState state = entry.getKey();
            assertEquals(entry.getValue(), bookingService.getByBooker(booker.getId(), state).size(),
                    "арендатор, состояние " + state);
            assertEquals(entry.getValue(), bookingService.getByOwner(owner.getId(), state).size(),
                    "владелец, состояние " + state);
        }

        List<BookingDto> all = bookingService.getByBooker(booker.getId(), BookingState.ALL);
        assertEquals(rejected.getId(), all.get(0).getId());
    }

    @Test
    @DisplayName("Списки броней для неизвестного пользователя дают ошибку «не найдено»")
    void listsThrowNotFoundForUnknownUser() {
        assertThrows(NotFoundException.class, () -> bookingService.getByBooker(9999L, BookingState.ALL));
        assertThrows(NotFoundException.class, () -> bookingService.getByOwner(9999L, BookingState.ALL));
    }

    private Booking saveBooking(LocalDateTime start, LocalDateTime end, BookingStatus status) {
        Booking booking = new Booking();
        booking.setStart(start);
        booking.setEnd(end);
        booking.setItem(item);
        booking.setBooker(booker);
        booking.setStatus(status);
        return bookingRepository.save(booking);
    }

    private BookingCreateDto createDto(Long itemId, int startDays, int endDays) {
        LocalDateTime now = LocalDateTime.now();
        BookingCreateDto dto = new BookingCreateDto();
        dto.setItemId(itemId);
        dto.setStart(now.plusDays(startDays));
        dto.setEnd(now.plusDays(endDays));
        return dto;
    }
}
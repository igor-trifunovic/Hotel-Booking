package com.example.hotelbookingapp.service;

import com.example.hotelbookingapp.dto.ReservationRequest;
import com.example.hotelbookingapp.enums.Role;
import com.example.hotelbookingapp.enums.RoomType;
import com.example.hotelbookingapp.exception.ConflictException;
import com.example.hotelbookingapp.model.Hotel;
import com.example.hotelbookingapp.model.Room;
import com.example.hotelbookingapp.model.User;
import com.example.hotelbookingapp.repository.HotelRepository;
import com.example.hotelbookingapp.repository.ReservationRepository;
import com.example.hotelbookingapp.repository.UserRepository;
import com.example.hotelbookingapp.support.AbstractIntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The overlap check and the insert in {@code createReservation} are two separate
 * statements. {@code @Transactional} makes them atomic, which is not the same as
 * isolated: without a lock, several transactions can all read "this room is free"
 * before any of them has written, and every one of them then writes.
 * <p>
 * This test releases eight guests at the same instant against a single room, so
 * that interleaving is forced rather than hoped for.
 */
class ReservationConcurrencyTest extends AbstractIntegrationTest {

    private static final int CONCURRENT_GUESTS = 8;

    @Autowired
    private ReservationService reservationService;
    @Autowired
    private HotelRepository hotelRepository;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private ReservationRepository reservationRepository;

    private Long roomId;
    private List<String> guestEmails;

    @BeforeEach
    void seedOneRoomAndEightGuests() {
        reservationRepository.deleteAll();

        Hotel hotel = new Hotel();
        hotel.setName("Concurrency Test Hotel");
        hotel.setLocation("Testville");

        Room room = new Room();
        room.setRoomNumber("101");
        room.setRoomType(RoomType.DOUBLE_BED);
        room.setRoomPrice(new BigDecimal("120.00"));
        room.setHotel(hotel);
        hotel.getRooms().add(room);

        roomId = hotelRepository.save(hotel).getRooms().getFirst().getId();

        // Unique emails, so the seed never collides with rows another test left behind.
        guestEmails = new ArrayList<>();
        for (int i = 0; i < CONCURRENT_GUESTS; i++) {
            String email = "guest-" + UUID.randomUUID() + "@example.com";
            userRepository.save(User.builder()
                    .name("Guest " + i)
                    .email(email)
                    .password("not-used-by-this-test")
                    .role(Role.USER)
                    .build());
            guestEmails.add(email);
        }
    }

    @Test
    void onlyOneGuestCanBookTheSameRoomForTheSameDates() throws Exception {
        LocalDate checkIn = LocalDate.now().plusDays(30);
        LocalDate checkOut = checkIn.plusDays(3);

        CyclicBarrier allAtOnce = new CyclicBarrier(CONCURRENT_GUESTS);
        ExecutorService pool = Executors.newFixedThreadPool(CONCURRENT_GUESTS);

        List<Future<String>> attempts = new ArrayList<>();
        for (String email : guestEmails) {
            attempts.add(pool.submit(() -> {
                // SecurityContextHolder is thread-local, so each guest authenticates
                // on its own thread exactly as a real request would.
                authenticateAs(email);
                try {
                    allAtOnce.await(15, TimeUnit.SECONDS);
                    reservationService.createReservation(request(checkIn, checkOut));
                    return "BOOKED";
                } catch (ConflictException e) {
                    return "REJECTED";
                } catch (Exception e) {
                    return "FAILED: " + e.getClass().getSimpleName() + " - " + e.getMessage();
                } finally {
                    SecurityContextHolder.clearContext();
                }
            }));
        }

        List<String> outcomes = new ArrayList<>();
        for (Future<String> attempt : attempts) {
            outcomes.add(attempt.get(90, TimeUnit.SECONDS));
        }
        pool.shutdown();

        assertThat(outcomes)
                .as("every attempt must either book the room or be rejected as a conflict")
                .containsOnly("BOOKED", "REJECTED");

        assertThat(outcomes)
                .filteredOn("BOOKED"::equals)
                .as("exactly one of %d simultaneous guests may win the room", CONCURRENT_GUESTS)
                .hasSize(1);

        assertThat(reservationRepository.count())
                .as("the room must be booked exactly once, whatever the thread interleaving")
                .isEqualTo(1L);
    }

    private void authenticateAs(String email) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(email, null, List.of()));
    }

    private ReservationRequest request(LocalDate checkIn, LocalDate checkOut) {
        ReservationRequest request = new ReservationRequest();
        request.setRoomId(roomId);
        request.setCheckInDate(checkIn);
        request.setCheckOutDate(checkOut);
        return request;
    }
}

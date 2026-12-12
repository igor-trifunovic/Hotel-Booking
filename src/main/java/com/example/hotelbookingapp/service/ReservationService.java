package com.example.hotelbookingapp.service;

import com.example.hotelbookingapp.dto.ReservationRequest;
import com.example.hotelbookingapp.enums.ReservationStatus;
import com.example.hotelbookingapp.exception.ConflictException;
import com.example.hotelbookingapp.model.*;
import com.example.hotelbookingapp.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.NoSuchElementException;

@Service
@RequiredArgsConstructor
public class ReservationService {

    private final ReservationRepository reservationRepository;
    private final RoomRepository roomRepository;
    private final UserRepository userRepository;

    // Create a new reservation
    @Transactional
    public Reservation createReservation(ReservationRequest request) {
        long numberOfNights = ChronoUnit.DAYS.between(
                request.getCheckInDate(), request.getCheckOutDate());

        if (numberOfNights <= 0)
            throw new IllegalArgumentException("Check-out date must be after check-in date.");

        // Lock the room row for the rest of this transaction BEFORE looking for a
        // conflict. Competing bookings for the same room queue here, which is what
        // makes the check below and the insert that follows it atomic.
        Room room = roomRepository.findByIdForUpdate(request.getRoomId())
                .orElseThrow(() -> new NoSuchElementException("Room not found with ID: " + request.getRoomId()));

        if (reservationRepository.existsConflictingReservation(
            request.getRoomId(),
            request.getCheckInDate(),
            request.getCheckOutDate(),
            ReservationStatus.CANCELLED
        )) {
            throw new ConflictException("Room already booked.");
        }

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String email = authentication.getName();

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new NoSuchElementException("User with email " + email + " not found"));

        Reservation reservation = new Reservation();
        reservation.setRoom(room);
        reservation.setUser(user);
        reservation.setCheckInDate(request.getCheckInDate());
        reservation.setCheckOutDate(request.getCheckOutDate());
        reservation.setReservationStatus(ReservationStatus.CREATED);
        reservation.setDateCreated(LocalDateTime.now());
        reservation.setTotalPrice(room.getRoomPrice().multiply(BigDecimal.valueOf(numberOfNights)));

        return reservationRepository.save(reservation);
    }

    // Update reservation
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Reservation updateReservation(
            Long reservationId, LocalDate checkInDate, LocalDate checkOutDate) {
        Reservation reservation = reservationRepository.findById(reservationId)
                .orElseThrow(() -> new NoSuchElementException("Reservation with ID " + reservationId + " not found."));

        verifyOwnership(reservation);

        long numberOfNights = ChronoUnit.DAYS.between(checkInDate, checkOutDate);

        if (numberOfNights <= 0) throw new IllegalArgumentException("Invalid date range.");

        Long roomId = reservation.getRoom().getId();
        // READ_COMMITTED lets the overlap query see bookings committed while waiting for this lock.
        Room room = roomRepository.findByIdForUpdate(roomId)
                .orElseThrow(() -> new NoSuchElementException("Room not found with ID: " + roomId));

        // Conflict check: ensure the new dates don't overlap another active reservation
        if (reservationRepository.hasConflictExcludingReservation(
                roomId, checkInDate, checkOutDate,
                ReservationStatus.CANCELLED, reservationId)) {
            throw new ConflictException("Room is already booked for the selected dates.");
        }

        BigDecimal newTotalReservationPrice = room.getRoomPrice()
                .multiply(BigDecimal.valueOf(numberOfNights));

        reservation.setCheckInDate(checkInDate);
        reservation.setCheckOutDate(checkOutDate);
        reservation.setTotalPrice(newTotalReservationPrice);

        return reservationRepository.save(reservation);
    }

    //Cancel reservation
    @Transactional
    public void cancelReservation(Long reservationId) {
        Reservation reservation = reservationRepository.findById(reservationId)
                    .orElseThrow(() -> new NoSuchElementException
                            ("Reservation with ID " + reservationId + " not found."));

        verifyOwnership(reservation);

        reservation.setReservationStatus(ReservationStatus.CANCELLED);
        reservationRepository.save(reservation);
    }

    // Verifies that the currently authenticated user owns the reservation
    private void verifyOwnership(Reservation reservation) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String email = authentication.getName();

        if (!reservation.getUser().getEmail().equals(email)) {
            throw new SecurityException("Forbidden");
        }
    }

    // Get all reservations for the specific hotel
    public List<Reservation> getReservationsByHotel(Long hotelId) {
        return reservationRepository.findByRoomHotelId(hotelId);
    }

    // Get all reservations that belong to the specific user
    public List<Reservation> getMyReservations() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String email = authentication.getName();

        return reservationRepository.findByUserEmail(email);
    }

}
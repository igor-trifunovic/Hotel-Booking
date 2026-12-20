package com.example.hotelmanagementsystem.service;

import com.example.hotelmanagementsystem.dto.ReservationRequest;
import com.example.hotelmanagementsystem.dto.StaffReservationRequest;
import com.example.hotelmanagementsystem.enums.ReservationStatus;
import com.example.hotelmanagementsystem.exception.ConflictException;
import com.example.hotelmanagementsystem.model.*;
import com.example.hotelmanagementsystem.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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
    private final HotelStaffAccess staffAccess;

    // Create a new reservation
    @Transactional
    public Reservation createReservation(ReservationRequest request) {
        long numberOfNights = requireValidStay(request.getCheckInDate(), request.getCheckOutDate());
        // Lock before the overlap query so competing requests see committed bookings.
        Room room = roomRepository.findByIdForUpdate(request.getRoomId())
                .orElseThrow(() -> new NoSuchElementException("Room not found with ID: " + request.getRoomId()));
        requireAvailable(room, request);

        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        User guest = userRepository.findByEmail(email)
                .orElseThrow(() -> new NoSuchElementException("User with email " + email + " not found"));
        return saveBooking(room, guest, request, numberOfNights);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Reservation createStaffReservation(String staffEmail, Long hotelId, StaffReservationRequest request) {
        staffAccess.requireMembership(staffEmail, hotelId);
        long numberOfNights = requireValidStay(request.getCheckInDate(), request.getCheckOutDate());
        Room room = roomRepository.findHotelRoomForUpdate(request.getRoomId(), hotelId)
                .orElseThrow(() -> new NoSuchElementException("Room not found in this hotel."));
        requireAvailable(room, request);

        User guest = userRepository.findById(request.getGuestId())
                .orElseThrow(() -> new NoSuchElementException("Guest not found."));
        return saveBooking(room, guest, request, numberOfNights);
    }

    private long requireValidStay(LocalDate checkIn, LocalDate checkOut) {
        long nights = ChronoUnit.DAYS.between(checkIn, checkOut);
        if (nights <= 0) {
            throw new IllegalArgumentException("Check-out date must be after check-in date.");
        }
        return nights;
    }

    private void requireAvailable(Room room, ReservationRequest request) {
        if (reservationRepository.existsConflictingReservation(
                room.getId(), request.getCheckInDate(), request.getCheckOutDate(), ReservationStatus.CANCELLED)) {
            throw new ConflictException("Room already booked.");
        }
    }

    private Reservation saveBooking(Room room, User guest, ReservationRequest request, long numberOfNights) {
        Reservation reservation = new Reservation();
        reservation.setRoom(room);
        reservation.setUser(guest);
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
        Room room = lockReservationRoom(reservationId);
        Reservation reservation = findReservation(reservationId);
        verifyOwnership(reservation);
        long numberOfNights = requireValidStay(checkInDate, checkOutDate);

        // Conflict check: ensure the new dates don't overlap another active reservation
        if (reservationRepository.hasConflictExcludingReservation(
                room.getId(), checkInDate, checkOutDate,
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

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void cancelReservation(Long reservationId) {
        lockReservationRoom(reservationId);
        Reservation reservation = findReservation(reservationId);
        verifyOwnership(reservation);
        reservation.setReservationStatus(ReservationStatus.CANCELLED);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void cancelStaffReservation(String staffEmail, Long hotelId, Long reservationId) {
        staffAccess.requireMembership(staffEmail, hotelId);
        roomRepository.findHotelReservationRoomForUpdate(hotelId, reservationId)
                .orElseThrow(() -> new NoSuchElementException("Reservation not found in this hotel."));
        findReservation(reservationId).setReservationStatus(ReservationStatus.CANCELLED);
    }

    private Room lockReservationRoom(Long reservationId) {
        return roomRepository.findReservationRoomForUpdate(reservationId)
                .orElseThrow(() -> new NoSuchElementException("Reservation with ID " + reservationId + " not found."));
    }

    private Reservation findReservation(Long reservationId) {
        return reservationRepository.findById(reservationId)
                .orElseThrow(() -> new NoSuchElementException("Reservation with ID " + reservationId + " not found."));
    }

    // Verifies that the currently authenticated user owns the reservation
    private void verifyOwnership(Reservation reservation) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String email = authentication.getName();

        if (!reservation.getUser().getEmail().equals(email)) {
            throw new SecurityException("Forbidden");
        }
    }

    @Transactional(readOnly = true)
    public Page<Reservation> getStaffReservations(String staffEmail, Long hotelId, Pageable pageable) {
        staffAccess.requireMembership(staffEmail, hotelId);
        return reservationRepository.findActiveByHotel(hotelId, ReservationStatus.CANCELLED, pageable);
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
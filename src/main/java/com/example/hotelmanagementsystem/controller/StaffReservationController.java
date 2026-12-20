package com.example.hotelmanagementsystem.controller;

import com.example.hotelmanagementsystem.dto.PageResponse;
import com.example.hotelmanagementsystem.dto.ReservationResponse;
import com.example.hotelmanagementsystem.dto.StaffReservationRequest;
import com.example.hotelmanagementsystem.service.ReservationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/staff/hotels/{hotelId}/reservations")
public class StaffReservationController {

    private final ReservationService reservations;

    @GetMapping
    public PageResponse<ReservationResponse> list(Principal staff, @PathVariable Long hotelId, Pageable pageable) {
        return PageResponse.from(reservations.getStaffReservations(staff.getName(), hotelId, pageable)
                .map(ReservationResponse::from));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReservationResponse create(Principal staff, @PathVariable Long hotelId,
                                      @Valid @RequestBody StaffReservationRequest request) {
        return ReservationResponse.from(reservations.createStaffReservation(staff.getName(), hotelId, request));
    }

    @DeleteMapping("/{reservationId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancel(Principal staff, @PathVariable Long hotelId, @PathVariable Long reservationId) {
        reservations.cancelStaffReservation(staff.getName(), hotelId, reservationId);
    }
}

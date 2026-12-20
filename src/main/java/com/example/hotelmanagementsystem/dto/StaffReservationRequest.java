package com.example.hotelmanagementsystem.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class StaffReservationRequest extends ReservationRequest {

    @NotNull(message = "Guest ID is required.")
    @Positive
    private Long guestId;
}

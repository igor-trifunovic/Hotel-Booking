package com.example.hotelmanagementsystem.dto;

import com.example.hotelmanagementsystem.enums.RoomType;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CreateRoomRequest(

    @NotNull(message = "Hotel ID is required")
    Long hotelId,

    @NotBlank(message = "Room number is required")
    @Size(max = 20)
    String roomNumber,

    @NotNull(message = "Room type is required")
    RoomType roomType,

    @NotNull(message = "Price is required")
    @Positive(message = "Price must be positive")
    @Digits(integer = 8, fraction = 2)
    BigDecimal price

) {}
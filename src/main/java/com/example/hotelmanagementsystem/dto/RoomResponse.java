package com.example.hotelmanagementsystem.dto;

import com.example.hotelmanagementsystem.enums.RoomType;
import com.example.hotelmanagementsystem.model.Room;

import java.math.BigDecimal;

public record RoomResponse(
    Long id,
    String roomNumber,
    RoomType roomType,
    BigDecimal roomPrice,
    Long hotelId
) {
    public static RoomResponse from(Room room) {
        return new RoomResponse(
            room.getId(),
            room.getRoomNumber(),
            room.getRoomType(),
            room.getRoomPrice(),
            room.getHotel().getId()
        );
    }
}
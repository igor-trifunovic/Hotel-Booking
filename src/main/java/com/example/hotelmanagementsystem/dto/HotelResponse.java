package com.example.hotelmanagementsystem.dto;

import com.example.hotelmanagementsystem.model.Hotel;

import java.util.List;

public record HotelResponse(
    Long id,
    String name,
    String location,
    String description,
    String imageURL,
    List<HotelImageResponse> images,
    List<RoomResponse> rooms
) {
    public static HotelResponse from(Hotel hotel) {
        return new HotelResponse(
            hotel.getId(),
            hotel.getName(),
            hotel.getLocation(),
            hotel.getDescription(),
            hotel.getImageURL(),
            hotel.getImages().stream().map(HotelImageResponse::from).toList(),
            hotel.getRooms().stream().map(RoomResponse::from).toList()
        );
    }
}
package com.example.hotelmanagementsystem.dto;

import com.example.hotelmanagementsystem.model.HotelImage;

public record HotelImageResponse(
    Long id,
    String imageURL,
    int sortOrder
) {
    public static HotelImageResponse from(HotelImage image) {
        return new HotelImageResponse(
            image.getId(),
            image.getImageURL(),
            image.getSortOrder()
        );
    }
}

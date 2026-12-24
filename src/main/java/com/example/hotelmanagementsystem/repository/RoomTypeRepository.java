package com.example.hotelmanagementsystem.repository;

import com.example.hotelmanagementsystem.model.RoomType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RoomTypeRepository extends JpaRepository<RoomType, Long> {

    Optional<RoomType> findByHotelIdAndName(Long hotelId, String name);
}

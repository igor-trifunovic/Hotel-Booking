package com.example.hotelmanagementsystem.repository;

import com.example.hotelmanagementsystem.model.RoomBed;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RoomBedRepository extends JpaRepository<RoomBed, Long> {

    List<RoomBed> findByHotelIdAndRoomId(Long hotelId, Long roomId);
}

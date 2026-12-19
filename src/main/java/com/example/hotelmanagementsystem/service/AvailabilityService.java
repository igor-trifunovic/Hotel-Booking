package com.example.hotelmanagementsystem.service;

import com.example.hotelmanagementsystem.enums.ReservationStatus;
import com.example.hotelmanagementsystem.model.Room;
import com.example.hotelmanagementsystem.repository.ReservationRepository;
import com.example.hotelmanagementsystem.repository.RoomRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AvailabilityService {

    private final ReservationRepository reservationRepository;
    private final RoomRepository roomRepository;

    public List<Room> getAvailableRooms(
            Long hotelId, LocalDate checkIn, LocalDate checkOut) {
        List<Room> rooms = roomRepository.findByHotelId(hotelId);

        // Checks if there are overlapping reservations, ignoring the canceled ones
        return rooms.stream()
                    .filter(room -> !reservationRepository
                    .existsConflictingReservation(room.getId(), checkIn, checkOut, ReservationStatus.CANCELLED))
                    .toList();
    }

}
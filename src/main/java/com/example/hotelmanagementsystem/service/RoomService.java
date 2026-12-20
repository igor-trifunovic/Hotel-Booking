package com.example.hotelmanagementsystem.service;

import com.example.hotelmanagementsystem.dto.CreateRoomRequest;
import com.example.hotelmanagementsystem.exception.ConflictException;
import com.example.hotelmanagementsystem.model.Hotel;
import com.example.hotelmanagementsystem.model.Room;
import com.example.hotelmanagementsystem.repository.HotelRepository;
import com.example.hotelmanagementsystem.repository.RoomRepository;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.NoSuchElementException;

@Service
public class RoomService {

    private final RoomRepository roomRepository;
    private final HotelRepository hotelRepository;

    private final HotelStaffAccess staffAccess;

    public RoomService(RoomRepository roomRepository, HotelRepository hotelRepository,
                       HotelStaffAccess staffAccess) {
        this.staffAccess = staffAccess;
        this.roomRepository = roomRepository;
        this.hotelRepository = hotelRepository;
    }

    public List<Room> getStaffInventory(String email, Long hotelId) {
        staffAccess.requireMembership(email, hotelId);
        return getRoomsByHotel(hotelId);
    }

    public Room createStaffRoom(String email, CreateRoomRequest request) {
        staffAccess.requireMembership(email, request.hotelId());
        return createRoom(request);
    }

    public List<Room> getRoomsByHotel(Long hotelId) {
        return roomRepository.findByHotelId(hotelId);
    }

    public Room createRoom(CreateRoomRequest request) {
        Hotel hotel = hotelRepository.findById(request.hotelId())
                .orElseThrow(() -> new NoSuchElementException("Hotel not found."));

        Room room = new Room();
        room.setRoomNumber(request.roomNumber());
        room.setRoomType(request.roomType());
        room.setRoomPrice(request.price());

        room.setHotel(hotel);

        try {
            return roomRepository.saveAndFlush(room);
        } catch (DataIntegrityViolationException exception) {
            if (exception.getCause() instanceof ConstraintViolationException violation
                    && "uq_room_hotel_number".equals(violation.getConstraintName())) {
                throw new ConflictException("This hotel already has a room with that number.");
            }
            throw exception;
        }
    }

}
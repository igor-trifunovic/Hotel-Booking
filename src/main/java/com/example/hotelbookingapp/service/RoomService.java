package com.example.hotelbookingapp.service;

import com.example.hotelbookingapp.dto.CreateRoomRequest;
import com.example.hotelbookingapp.exception.ConflictException;
import com.example.hotelbookingapp.model.Hotel;
import com.example.hotelbookingapp.model.Room;
import com.example.hotelbookingapp.repository.HotelRepository;
import com.example.hotelbookingapp.repository.RoomRepository;
import com.example.hotelbookingapp.repository.UserRepository;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.NoSuchElementException;

@Service
public class RoomService {

    private final RoomRepository roomRepository;
    private final HotelRepository hotelRepository;

    private final UserRepository userRepository;

    public RoomService(RoomRepository roomRepository, HotelRepository hotelRepository,
                       UserRepository userRepository) {
        this.userRepository = userRepository;
        this.roomRepository = roomRepository;
        this.hotelRepository = hotelRepository;
    }

    public List<Room> getStaffInventory(String email, Long hotelId) {
        requireHotelStaff(email, hotelId);
        return getRoomsByHotel(hotelId);
    }

    public Room createStaffRoom(String email, CreateRoomRequest request) {
        requireHotelStaff(email, request.hotelId());
        return createRoom(request);
    }

    private void requireHotelStaff(String email, Long hotelId) {
        if (!userRepository.isStaffAtHotel(email, hotelId)) {
            throw new SecurityException("Access to this hotel's inventory is forbidden.");
        }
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
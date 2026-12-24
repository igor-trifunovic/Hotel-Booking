package com.example.hotelmanagementsystem.service;

import com.example.hotelmanagementsystem.dto.CreateRoomRequest;
import com.example.hotelmanagementsystem.exception.ConflictException;
import com.example.hotelmanagementsystem.model.BedType;
import com.example.hotelmanagementsystem.model.RoomBed;
import com.example.hotelmanagementsystem.model.RoomType;
import com.example.hotelmanagementsystem.model.Hotel;
import com.example.hotelmanagementsystem.repository.BedTypeRepository;
import com.example.hotelmanagementsystem.repository.RoomTypeRepository;
import com.example.hotelmanagementsystem.repository.RoomBedRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import com.example.hotelmanagementsystem.model.Room;
import com.example.hotelmanagementsystem.repository.HotelRepository;
import com.example.hotelmanagementsystem.repository.RoomRepository;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.NoSuchElementException;

@Service
@RequiredArgsConstructor
public class RoomService {

    private final RoomRepository roomRepository;
    private final HotelRepository hotelRepository;

    private final HotelStaffAccess staffAccess;

    private final RoomTypeRepository categories;
    private final BedTypeRepository bedTypes;
    private final RoomBedRepository roomBeds;

    public List<Room> getStaffInventory(String email, Long hotelId) {
        staffAccess.requireMembership(email, hotelId);
        return getRoomsByHotel(hotelId);
    }

    @Transactional
    public Room createStaffRoom(String email, CreateRoomRequest request) {
        staffAccess.requireMembership(email, request.hotelId());
        return createRoom(request);
    }

    public List<Room> getRoomsByHotel(Long hotelId) {
        return roomRepository.findByHotelId(hotelId);
    }

    @Transactional
    public Room createRoom(CreateRoomRequest request) {
        // Serialize first-time creation of the hotel's default category and bed types.
        Hotel hotel = hotelRepository.findByIdForUpdate(request.hotelId())
                .orElseThrow(() -> new NoSuchElementException("Hotel not found."));

        RoomType category = categories.findByHotelIdAndName(hotel.getId(), "Standard")
                .orElseGet(() -> categories.save(new RoomType(null, "Standard", null, request.price(), hotel)));
        int capacity = switch (request.roomType()) {
            case SINGLE_BED -> 1;
            case DOUBLE_BED -> 2;
        };
        String bedName = request.roomType().name();
        BedType bed = bedTypes.findByHotelIdAndName(hotel.getId(), bedName)
                .orElseGet(() -> bedTypes.save(new BedType(null, bedName, capacity, BigDecimal.ZERO, hotel)));

        Room room = new Room();
        room.setCategory(category);
        room.setPriceAdjustment(request.price().subtract(category.getBasePrice()).subtract(bed.getPrice()));
        room.setMaxOccupancy(bed.getCapacity());
        room.setMaxAdults(bed.getCapacity());
        room.setMaxChildren(bed.getCapacity() - 1);
        room.setRoomNumber(request.roomNumber());
        room.setRoomType(request.roomType());
        room.setRoomPrice(request.price());

        room.setHotel(hotel);

        try {
            Room saved = roomRepository.saveAndFlush(room);
            roomBeds.save(new RoomBed(saved, bed, 1));
            return saved;
        } catch (DataIntegrityViolationException exception) {
            if (exception.getCause() instanceof ConstraintViolationException violation
                    && "uq_room_hotel_number".equals(violation.getConstraintName())) {
                throw new ConflictException("This hotel already has a room with that number.");
            }
            throw exception;
        }
    }

}
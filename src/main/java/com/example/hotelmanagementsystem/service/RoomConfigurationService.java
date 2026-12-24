package com.example.hotelmanagementsystem.service;

import com.example.hotelmanagementsystem.dto.BedAssignment;
import com.example.hotelmanagementsystem.model.BedType;
import com.example.hotelmanagementsystem.model.Room;
import com.example.hotelmanagementsystem.model.RoomBed;
import com.example.hotelmanagementsystem.repository.BedTypeRepository;
import com.example.hotelmanagementsystem.repository.RoomBedRepository;
import com.example.hotelmanagementsystem.repository.RoomRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

@Service
@RequiredArgsConstructor
public class RoomConfigurationService {

    private final HotelStaffAccess staffAccess;
    private final RoomRepository rooms;
    private final BedTypeRepository bedTypes;
    private final RoomBedRepository roomBeds;

    @Transactional
    public void updateBedConfiguration(String email, Long hotelId, Long roomId, List<BedAssignment> beds) {
        staffAccess.requireMembership(email, hotelId);
        Room room = rooms.findHotelRoomForUpdate(roomId, hotelId)
                .orElseThrow(() -> new NoSuchElementException("Room not found in this hotel."));

        Map<Long, Integer> quantities = validateQuantities(beds);
        List<BedType> types = bedTypes.findByHotelIdAndIdIn(hotelId, List.copyOf(quantities.keySet()));
        if (types.size() != quantities.size()) {
            throw new NoSuchElementException("Bed type not found in this hotel.");
        }

        long capacity = 0;
        BigDecimal price = room.getCategory().getBasePrice().add(room.getPriceAdjustment());
        for (BedType type : types) {
            int quantity = quantities.get(type.getId());
            capacity += (long) type.getCapacity() * quantity;
            price = price.add(type.getPrice().multiply(BigDecimal.valueOf(quantity)));
        }
        if (capacity < room.getMaxOccupancy()) {
            throw new IllegalArgumentException("Bed capacity is below the room's maximum occupancy.");
        }
        if (price.signum() <= 0 || price.precision() - price.scale() > 8) {
            throw new IllegalArgumentException("The nightly price is outside the supported range.");
        }

        // Reuse existing rows to avoid a transient duplicate during Hibernate flush.
        Map<Long, RoomBed> existing = new HashMap<>();
        for (RoomBed bed : roomBeds.findByHotelIdAndRoomId(hotelId, roomId)) {
            existing.put(bed.getBedType().getId(), bed);
        }
        for (BedType type : types) {
            RoomBed bed = existing.remove(type.getId());
            int quantity = quantities.get(type.getId());
            if (bed == null) {
                roomBeds.save(new RoomBed(room, type, quantity));
            } else {
                bed.setQuantity(quantity);
            }
        }
        roomBeds.deleteAll(existing.values());
        room.setRoomPrice(price);
    }

    private Map<Long, Integer> validateQuantities(List<BedAssignment> beds) {
        if (beds == null || beds.isEmpty() || beds.size() > 3) {
            throw new IllegalArgumentException("A room must have one to three beds.");
        }
        Map<Long, Integer> quantities = new HashMap<>();
        int count = 0;
        for (BedAssignment bed : beds) {
            if (bed == null || bed.bedTypeId() == null || bed.quantity() < 1 || bed.quantity() > 3) {
                throw new IllegalArgumentException("Each bed type requires an ID and a quantity of one to three.");
            }
            if (quantities.put(bed.bedTypeId(), bed.quantity()) != null) {
                throw new IllegalArgumentException("Duplicate bed type in room configuration.");
            }
            count += bed.quantity();
        }
        if (count > 3) {
            throw new IllegalArgumentException("A room cannot have more than three beds.");
        }
        return quantities;
    }
}

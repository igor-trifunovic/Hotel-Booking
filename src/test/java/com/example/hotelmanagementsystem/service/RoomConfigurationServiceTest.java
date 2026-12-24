package com.example.hotelmanagementsystem.service;

import com.example.hotelmanagementsystem.dto.BedAssignment;
import com.example.hotelmanagementsystem.dto.CreateRoomRequest;
import com.example.hotelmanagementsystem.enums.RoomType;
import com.example.hotelmanagementsystem.model.Hotel;
import com.example.hotelmanagementsystem.model.Room;
import com.example.hotelmanagementsystem.repository.HotelRepository;
import com.example.hotelmanagementsystem.support.AbstractIntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;

import java.math.BigDecimal;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RoomConfigurationServiceTest extends AbstractIntegrationTest {

    @Autowired private RoomConfigurationService configurations;
    @Autowired private HotelRepository hotels;
    @Autowired private RoomService rooms;
    @Autowired private JdbcClient jdbc;

    private final String email = UUID.randomUUID() + "@example.com";
    private Long hotelId;
    private Long roomId;
    private Long single;
    private Long doubleBed;

    @BeforeEach
    void prepareHotel() {
        hotelId = createHotel();
        roomId = createDoubleRoom(hotelId).getId();
        Long userId = jdbc.sql("""
                INSERT INTO users (name, email, password, role)
                VALUES ('Staff', ?, 'unused', 'USER') RETURNING id
                """).param(email).query(Long.class).single();
        jdbc.sql("INSERT INTO hotel_staff (user_id, hotel_id) VALUES (?, ?)")
                .params(userId, hotelId).update();
        doubleBed = jdbc.sql("SELECT bed_type_id FROM room_bed WHERE room_id = ?")
                .param(roomId).query(Long.class).single();
        single = jdbc.sql("""
                INSERT INTO bed_type (hotel_id, name, capacity, price)
                VALUES (?, 'SINGLE_BED', 1, 10.50) RETURNING id
                """).param(hotelId).query(Long.class).single();
    }

    @Test
    void replacesTheEntireConfigurationAndRecalculatesTheNightlyRate() {
        update(new BedAssignment(doubleBed, 1), new BedAssignment(single, 1));
        assertThat(nightlyRate()).isEqualByComparingTo("130.50");
        update(new BedAssignment(single, 2));
        assertThat(nightlyRate()).isEqualByComparingTo("141.00");
        assertThat(jdbc.sql("SELECT quantity FROM room_bed WHERE room_id = ?")
                .param(roomId).query(Integer.class).list()).containsExactly(2);
    }

    @Test
    void deniesUnauthorizedStaffAndForeignRoomsOrBeds() {
        Long otherHotel = createHotel();
        Long otherRoom = createDoubleRoom(otherHotel).getId();
        Long otherBed = jdbc.sql("SELECT bed_type_id FROM room_bed WHERE room_id = ?")
                .param(otherRoom).query(Long.class).single();

        assertThatThrownBy(() -> configurations.updateBedConfiguration(email, otherHotel, otherRoom,
                List.of(new BedAssignment(otherBed, 1)))).isInstanceOf(SecurityException.class);
        assertThatThrownBy(() -> configurations.updateBedConfiguration(email, hotelId, otherRoom,
                List.of(new BedAssignment(doubleBed, 1)))).isInstanceOf(NoSuchElementException.class);
        assertThatThrownBy(() -> update(new BedAssignment(otherBed, 1)))
                .isInstanceOf(NoSuchElementException.class);
        assertThatThrownBy(() -> jdbc.sql("""
                INSERT INTO room_bed (hotel_id, room_id, bed_type_id, quantity) VALUES (?, ?, ?, 1)
                """).params(hotelId, roomId, otherBed).update())
                .isInstanceOf(DataIntegrityViolationException.class).hasMessageContaining("fk_room_bed_type");
        assertThatThrownBy(() -> jdbc.sql("UPDATE room SET room_type_id = (SELECT room_type_id FROM room WHERE id = ?) WHERE id = ?")
                .params(otherRoom, roomId).update())
                .isInstanceOf(DataIntegrityViolationException.class).hasMessageContaining("fk_room_category");
    }

    @Test
    void rejectsInvalidConfigurationsWithoutLosingExistingBeds() {
        assertThatThrownBy(() -> update()).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> update(new BedAssignment(single, 0))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> update(new BedAssignment(single, 1))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> update(new BedAssignment(single, 1), new BedAssignment(single, 1)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> update(new BedAssignment(single, 2), new BedAssignment(doubleBed, 2)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(nightlyRate()).isEqualByComparingTo("120.00");
        assertThat(jdbc.sql("SELECT bed_type_id FROM room_bed WHERE room_id = ?")
                .param(roomId).query(Long.class).list()).containsExactly(doubleBed);
    }

    private void update(BedAssignment... beds) {
        configurations.updateBedConfiguration(email, hotelId, roomId, List.of(beds));
    }

    private BigDecimal nightlyRate() {
        return jdbc.sql("SELECT price FROM room WHERE id = ?").param(roomId).query(BigDecimal.class).single();
    }

    private Long createHotel() {
        Hotel hotel = new Hotel();
        hotel.setName("Test hotel");
        hotel.setLocation("Berlin");
        return hotels.save(hotel).getId();
    }

    private Room createDoubleRoom(Long id) {
        return rooms.createRoom(new CreateRoomRequest(id, "101", RoomType.DOUBLE_BED, new BigDecimal("120.00")));
    }
}

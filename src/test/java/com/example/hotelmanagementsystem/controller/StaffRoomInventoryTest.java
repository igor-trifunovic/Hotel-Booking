package com.example.hotelmanagementsystem.controller;

import com.example.hotelmanagementsystem.dto.BedAssignment;
import com.example.hotelmanagementsystem.enums.Role;
import com.example.hotelmanagementsystem.model.Hotel;
import com.example.hotelmanagementsystem.model.User;
import com.example.hotelmanagementsystem.repository.HotelRepository;
import com.example.hotelmanagementsystem.repository.UserRepository;
import com.example.hotelmanagementsystem.service.JWTService;
import com.example.hotelmanagementsystem.support.AbstractIntegrationTest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class StaffRoomInventoryTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private HotelRepository hotels;
    @Autowired
    private UserRepository users;
    @Autowired
    private JWTService tokens;
    @Autowired
    private JdbcClient jdbc;
    @Autowired
    private ObjectMapper json;

    @Test
    void staffCanManageRoomsOnlyAtTheirAssignedHotel() throws Exception {
        long assignedHotelId = saveHotel("Assigned Hotel");
        long otherHotelId = saveHotel("Other Hotel");
        User staff = users.save(User.builder()
                .name("Inventory Staff")
                .email(UUID.randomUUID() + "@example.com")
                .password("unused-test-value")
                .role(Role.USER)
                .build());
        jdbc.sql("INSERT INTO hotel_staff (user_id, hotel_id) VALUES (:userId, :hotelId)")
                .param("userId", staff.getId())
                .param("hotelId", assignedHotelId)
                .update();
        String bearer = "Bearer " + tokens.generateToken(staff);

        mvc.perform(get("/api/staff/rooms").param("hotelId", Long.toString(assignedHotelId)))
                .andExpect(status().isUnauthorized());
        mvc.perform(inventory("Bearer invalid-token", assignedHotelId))
                .andExpect(status().isUnauthorized());
        User admin = users.save(User.builder()
                .name("Platform Admin")
                .email(UUID.randomUUID() + "@example.com")
                .password("unused-test-value")
                .role(Role.ADMIN)
                .build());
        String adminBearer = "Bearer " + tokens.generateToken(admin);
        mvc.perform(inventory(adminBearer, assignedHotelId)).andExpect(status().isForbidden());

        mvc.perform(get("/api/rooms").param("hotelId", Long.toString(assignedHotelId)))
                .andExpect(status().isOk());
        mvc.perform(post("/api/rooms").header(HttpHeaders.AUTHORIZATION, bearer)
                .contentType(MediaType.APPLICATION_JSON).content(roomBody(assignedHotelId)))
                .andExpect(status().isForbidden());
        mvc.perform(inventory(bearer, otherHotelId)).andExpect(status().isForbidden());
        mvc.perform(createRoom(bearer, otherHotelId)).andExpect(status().isForbidden());

        var created = mvc.perform(createRoom(bearer, assignedHotelId))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.roomNumber").value("101"))
                .andExpect(jsonPath("$.roomType").value("DOUBLE_BED"))
                .andReturn();
        long roomId = json.readTree(created.getResponse().getContentAsString())
                .get("id").asLong();

        mvc.perform(createRoom(bearer, assignedHotelId)).andExpect(status().isConflict());

        mvc.perform(inventory(bearer, assignedHotelId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].roomNumber").value("101"));

        long singleBedId = jdbc.sql("""
                INSERT INTO bed_type (hotel_id, name, capacity, price)
                VALUES (:hotelId, 'SINGLE_BED', 1, 0) RETURNING id
                """).param("hotelId", assignedHotelId).query(Long.class).single();

        mvc.perform(updateBeds(bearer, assignedHotelId, roomId, singleBedId, 2))
                .andExpect(status().isNoContent());
        assertSingleBedConfiguration(assignedHotelId, roomId, singleBedId);

        jdbc.sql("DELETE FROM hotel_staff WHERE user_id = :userId AND hotel_id = :hotelId")
                .param("userId", staff.getId()).param("hotelId", assignedHotelId).update();
        mvc.perform(inventory(bearer, assignedHotelId)).andExpect(status().isForbidden());
        mvc.perform(createRoom(bearer, assignedHotelId)).andExpect(status().isForbidden());
        mvc.perform(updateBeds(bearer, assignedHotelId, roomId, singleBedId, 3))
                .andExpect(status().isForbidden());
        assertSingleBedConfiguration(assignedHotelId, roomId, singleBedId);
    }

    private MockHttpServletRequestBuilder updateBeds(String bearer, long hotelId, long roomId,
                                                      long bedTypeId, int quantity) {
        return put("/api/staff/rooms/{roomId}/beds", roomId)
                .header(HttpHeaders.AUTHORIZATION, bearer)
                .param("hotelId", Long.toString(hotelId))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        [{"bedTypeId":%d,"quantity":%d}]
                        """.formatted(bedTypeId, quantity));
    }

    private void assertSingleBedConfiguration(long hotelId, long roomId, long singleBedId) {
        var beds = jdbc.sql("""
                SELECT bed_type_id, quantity FROM room_bed
                WHERE hotel_id = :hotelId AND room_id = :roomId
                """).param("hotelId", hotelId).param("roomId", roomId)
                .query((rs, row) -> new BedAssignment(rs.getLong("bed_type_id"), rs.getInt("quantity")))
                .list();
        assertThat(beds).containsExactly(new BedAssignment(singleBedId, 2));
    }

    private long saveHotel(String name) {
        Hotel hotel = new Hotel();
        hotel.setName(name);
        hotel.setLocation("Berlin");
        return hotels.save(hotel).getId();
    }

    private MockHttpServletRequestBuilder inventory(String bearer, long hotelId) {
        return get("/api/staff/rooms").header(HttpHeaders.AUTHORIZATION, bearer)
                .param("hotelId", Long.toString(hotelId));
    }

    private MockHttpServletRequestBuilder createRoom(String bearer, long hotelId) {
        return post("/api/staff/rooms").header(HttpHeaders.AUTHORIZATION, bearer)
                .contentType(MediaType.APPLICATION_JSON)
                .content(roomBody(hotelId));
    }

    private String roomBody(long hotelId) {
        return """
                {"hotelId":%d,"roomNumber":"101","roomType":"DOUBLE_BED","price":120.00}
                """.formatted(hotelId);
    }
}

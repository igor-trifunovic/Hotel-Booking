package com.example.hotelbookingapp.controller;

import com.example.hotelbookingapp.enums.Role;
import com.example.hotelbookingapp.model.Hotel;
import com.example.hotelbookingapp.model.User;
import com.example.hotelbookingapp.repository.HotelRepository;
import com.example.hotelbookingapp.repository.UserRepository;
import com.example.hotelbookingapp.service.JWTService;
import com.example.hotelbookingapp.support.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
                .andExpect(status().is4xxClientError());
        mvc.perform(inventory(bearer, otherHotelId)).andExpect(status().isForbidden());
        mvc.perform(createRoom(bearer, otherHotelId)).andExpect(status().isForbidden());

        mvc.perform(createRoom(bearer, assignedHotelId))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.roomNumber").value("101"))
                .andExpect(jsonPath("$.roomType").value("DOUBLE_BED"));
        mvc.perform(createRoom(bearer, assignedHotelId)).andExpect(status().isConflict());

        mvc.perform(inventory(bearer, assignedHotelId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].roomNumber").value("101"));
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
                .content("""
                        {"hotelId":%d,"roomNumber":"101","roomType":"DOUBLE_BED","price":120.00}
                        """.formatted(hotelId));
    }
}

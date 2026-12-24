package com.example.hotelmanagementsystem.controller;

import com.example.hotelmanagementsystem.enums.RoomType;
import com.example.hotelmanagementsystem.model.Hotel;
import com.example.hotelmanagementsystem.dto.CreateRoomRequest;
import com.example.hotelmanagementsystem.service.RoomService;
import com.example.hotelmanagementsystem.repository.HotelRepository;
import com.example.hotelmanagementsystem.support.AbstractIntegrationTest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import static org.hamcrest.Matchers.empty;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class ReservationWorkflowTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper json;
    @Autowired
    private HotelRepository hotels;
    @Autowired private RoomService roomService;

    @Test
    void bookingBlocksTheRoomUntilTheGuestCancels() throws Exception {
        Hotel hotel = new Hotel();
        hotel.setName("Reservation Workflow Hotel");
        hotel.setLocation("Berlin");

        Hotel saved = hotels.save(hotel);
        long roomId = roomService.createRoom(new CreateRoomRequest(
                saved.getId(), "101", RoomType.DOUBLE_BED, new BigDecimal("120.00"))).getId();

        String email = UUID.randomUUID() + "@example.com";
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name":"Demo Guest","email":"%s","password":"test-password-123"}
                        """.formatted(email)))
                .andExpect(status().isCreated());
        var login = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"%s","password":"test-password-123"}
                        """.formatted(email)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();
        String bearer = "Bearer " + json.readTree(login.getResponse().getContentAsString())
                .get("token").asText();

        LocalDate checkIn = LocalDate.now().plusDays(30);
        LocalDate checkOut = checkIn.plusDays(2);
        String booking = """
                {"roomId":%d,"checkInDate":"%s","checkOutDate":"%s"}
                """.formatted(roomId, checkIn, checkOut);
        var availability = get("/api/availability")
                .param("hotelId", saved.getId().toString())
                .param("checkIn", checkIn.toString())
                .param("checkOut", checkOut.toString());

        mvc.perform(availability).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].roomNumber").value("101"));

        var created = mvc.perform(post("/api/reservations")
                .header(HttpHeaders.AUTHORIZATION, bearer)
                .contentType(MediaType.APPLICATION_JSON).content(booking))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CREATED"))
                .andReturn();
        long reservationId = json.readTree(created.getResponse().getContentAsString())
                .get("id").asLong();

        mvc.perform(availability).andExpect(status().isOk())
                .andExpect(jsonPath("$", empty()));
        mvc.perform(post("/api/reservations")
                .header(HttpHeaders.AUTHORIZATION, bearer)
                .contentType(MediaType.APPLICATION_JSON).content(booking))
                .andExpect(status().isConflict());

        mvc.perform(delete("/api/reservations/{id}", reservationId)
                .header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isOk());
        mvc.perform(availability).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].roomNumber").value("101"));
    }
}

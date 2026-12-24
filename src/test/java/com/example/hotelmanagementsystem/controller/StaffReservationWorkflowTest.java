package com.example.hotelmanagementsystem.controller;

import com.example.hotelmanagementsystem.enums.Role;
import com.example.hotelmanagementsystem.enums.RoomType;
import com.example.hotelmanagementsystem.model.Hotel;
import com.example.hotelmanagementsystem.dto.CreateRoomRequest;
import com.example.hotelmanagementsystem.service.RoomService;
import com.example.hotelmanagementsystem.model.Room;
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

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class StaffReservationWorkflowTest extends AbstractIntegrationTest {

    private static final String STAFF_RESERVATIONS = "/api/staff/hotels/{hotelId}/reservations";

    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper json;
    @Autowired private HotelRepository hotels;
    @Autowired private RoomService roomService;
    @Autowired private UserRepository users;
    @Autowired private JWTService tokens;
    @Autowired private JdbcClient jdbc;

    @Test
    void staffCanBookAndCancelForAGuestWithinTheAssignedHotel() throws Exception {
        Room room = saveRoom("HMS 05 Assigned Hotel");
        Room otherRoom = saveRoom("HMS 05 Other Hotel");
        Long hotelId = room.getHotel().getId();
        Long otherHotelId = otherRoom.getHotel().getId();
        User staff = saveUser("Receptionist");
        User guest = saveUser("Guest");

        jdbc.sql("INSERT INTO hotel_staff (user_id, hotel_id) VALUES (:userId, :hotelId)")
                .param("userId", staff.getId()).param("hotelId", hotelId).update();
        String bearer = "Bearer " + tokens.generateToken(staff);
        String guestBearer = "Bearer " + tokens.generateToken(guest);
        LocalDate checkIn = LocalDate.now().plusDays(30);
        LocalDate checkOut = checkIn.plusDays(2);
        String booking = bookingBody(room.getId(), guest.getId(), checkIn, checkOut);

        mvc.perform(post(STAFF_RESERVATIONS, hotelId).contentType(MediaType.APPLICATION_JSON).content(booking))
                .andExpect(status().isUnauthorized());
        mvc.perform(create(guestBearer, hotelId, booking)).andExpect(status().isForbidden());
        mvc.perform(create(bearer, otherHotelId, booking)).andExpect(status().isForbidden());
        mvc.perform(create(bearer, hotelId, bookingBody(otherRoom.getId(), guest.getId(), checkIn, checkOut)))
                .andExpect(status().isNotFound());

        var created = mvc.perform(create(bearer, hotelId, booking))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.userId").value(is(guest.getId()), Long.class))
                .andExpect(jsonPath("$.totalPrice").value(240.0))
                .andReturn();
        long reservationId = json.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        var foreignBooking = mvc.perform(post("/api/reservations")
                .header(HttpHeaders.AUTHORIZATION, guestBearer).contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"roomId":%d,"checkInDate":"%s","checkOutDate":"%s"}
                        """.formatted(otherRoom.getId(), checkIn, checkOut)))
                .andExpect(status().isOk())
                .andReturn();
        long foreignId = json.readTree(foreignBooking.getResponse().getContentAsString()).get("id").asLong();
        mvc.perform(delete(STAFF_RESERVATIONS + "/{reservationId}", hotelId, foreignId)
                .header(HttpHeaders.AUTHORIZATION, bearer)).andExpect(status().isNotFound());
        mvc.perform(delete(STAFF_RESERVATIONS + "/{reservationId}", hotelId, reservationId))
                .andExpect(status().isUnauthorized());
        mvc.perform(create(bearer, hotelId, booking)).andExpect(status().isConflict());
        mvc.perform(create(bearer, hotelId, bookingBody(room.getId(), guest.getId(), checkOut, checkOut.plusDays(1))))
                .andExpect(status().isCreated());

        var availability = get("/api/availability")
                .param("hotelId", hotelId.toString())
                .param("checkIn", checkIn.toString())
                .param("checkOut", checkOut.toString());
        mvc.perform(availability).andExpect(status().isOk()).andExpect(jsonPath("$", empty()));

        mvc.perform(get(STAFF_RESERVATIONS, hotelId))
                .andExpect(status().isUnauthorized());
        mvc.perform(get(STAFF_RESERVATIONS, hotelId).header(HttpHeaders.AUTHORIZATION, guestBearer))
                .andExpect(status().isForbidden());
        mvc.perform(get(STAFF_RESERVATIONS, otherHotelId).header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isForbidden());
        mvc.perform(get(STAFF_RESERVATIONS, hotelId)
                .header(HttpHeaders.AUTHORIZATION, bearer).param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].checkInDate").value(checkOut.toString()))
                .andExpect(jsonPath("$.content[0].userName").value("Guest"));
        mvc.perform(get(STAFF_RESERVATIONS, hotelId)
                .header(HttpHeaders.AUTHORIZATION, bearer).param("size", "1").param("page", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.last").value(true))
                .andExpect(jsonPath("$.content[0].id").value(is(reservationId), Long.class));

        mvc.perform(delete(STAFF_RESERVATIONS + "/{reservationId}", otherHotelId, reservationId)
                .header(HttpHeaders.AUTHORIZATION, bearer)).andExpect(status().isForbidden());
        mvc.perform(delete(STAFF_RESERVATIONS + "/{reservationId}", hotelId, reservationId)
                .header(HttpHeaders.AUTHORIZATION, bearer)).andExpect(status().isNoContent());

        mvc.perform(get(STAFF_RESERVATIONS, hotelId).header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].checkInDate").value(checkOut.toString()));

        mvc.perform(availability).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].roomId").value(is(room.getId()), Long.class));
        mvc.perform(get("/api/search").param("query", room.getHotel().getName())
                .param("checkIn", checkIn.toString()).param("checkOut", checkOut.toString()))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].availableRooms").value(1));
    }

    private Room saveRoom(String hotelName) {
        Hotel hotel = new Hotel();
        hotel.setName(hotelName);
        hotel.setLocation("Berlin");
        Hotel saved = hotels.save(hotel);
        return roomService.createRoom(new CreateRoomRequest(
                saved.getId(), "101", RoomType.DOUBLE_BED, new BigDecimal("120.00")));
    }

    private User saveUser(String name) {
        return users.save(User.builder().name(name).email(UUID.randomUUID() + "@example.com")
                .password("unused-test-value").role(Role.USER).build());
    }

    private String bookingBody(Long roomId, Long guestId, LocalDate checkIn, LocalDate checkOut) {
        return """
                {"roomId":%d,"guestId":%d,"checkInDate":"%s","checkOutDate":"%s"}
                """.formatted(roomId, guestId, checkIn, checkOut);
    }

    private MockHttpServletRequestBuilder create(String bearer, Long hotelId, String booking) {
        return post(STAFF_RESERVATIONS, hotelId).header(HttpHeaders.AUTHORIZATION, bearer)
                .contentType(MediaType.APPLICATION_JSON).content(booking);
    }
}

package com.example.hotelmanagementsystem.controller;

import com.example.hotelmanagementsystem.dto.CreateRoomRequest;
import com.example.hotelmanagementsystem.dto.RoomResponse;
import com.example.hotelmanagementsystem.model.Room;
import com.example.hotelmanagementsystem.service.RoomService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/rooms")
public class RoomController {

    private final RoomService roomService;

    public RoomController(RoomService roomService) {
        this.roomService = roomService;
    }

    @PostMapping
    public RoomResponse createRoom(@RequestBody @Valid CreateRoomRequest request) {
        return RoomResponse.from(roomService.createRoom(request));
    }

    @GetMapping
    public List<RoomResponse> getRooms(@RequestParam Long hotelId) {
        return roomService.getRoomsByHotel(hotelId).stream()
                .map(RoomResponse::from)
                .toList();
    };

}
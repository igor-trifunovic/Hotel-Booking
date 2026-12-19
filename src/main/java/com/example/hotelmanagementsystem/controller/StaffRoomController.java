package com.example.hotelmanagementsystem.controller;

import com.example.hotelmanagementsystem.dto.CreateRoomRequest;
import com.example.hotelmanagementsystem.dto.RoomResponse;
import com.example.hotelmanagementsystem.service.RoomService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/staff/rooms")
public class StaffRoomController {

    private final RoomService roomService;

    public StaffRoomController(RoomService roomService) {
        this.roomService = roomService;
    }

    @GetMapping
    public List<RoomResponse> getInventory(Principal staff, @RequestParam Long hotelId) {
        return roomService.getStaffInventory(staff.getName(), hotelId).stream()
                .map(RoomResponse::from)
                .toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RoomResponse createRoom(Principal staff, @RequestBody @Valid CreateRoomRequest request) {
        return RoomResponse.from(roomService.createStaffRoom(staff.getName(), request));
    }
}

package com.example.hotelmanagementsystem.controller;

import com.example.hotelmanagementsystem.dto.BedAssignment;
import com.example.hotelmanagementsystem.dto.CreateRoomRequest;
import com.example.hotelmanagementsystem.dto.RoomResponse;
import com.example.hotelmanagementsystem.service.RoomConfigurationService;
import com.example.hotelmanagementsystem.service.RoomService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/staff/rooms")
public class StaffRoomController {

    private final RoomService roomService;
    private final RoomConfigurationService roomConfigurationService;

    public StaffRoomController(RoomService roomService, RoomConfigurationService roomConfigurationService) {
        this.roomService = roomService;
        this.roomConfigurationService = roomConfigurationService;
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

    @PutMapping("/{roomId}/beds")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updateBedConfiguration(Principal staff,
                                       @PathVariable Long roomId,
                                       @RequestParam Long hotelId,
                                       @RequestBody List<BedAssignment> beds) {
        roomConfigurationService.updateBedConfiguration(
                staff.getName(),
                hotelId,
                roomId,
                beds
        );
    }
}
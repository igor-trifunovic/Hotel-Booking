package com.example.hotelmanagementsystem.controller;

import com.example.hotelmanagementsystem.dto.CreateHotelRequest;
import com.example.hotelmanagementsystem.dto.HotelResponse;
import com.example.hotelmanagementsystem.dto.HotelSuggestionResponse;
import com.example.hotelmanagementsystem.dto.PageResponse;
import com.example.hotelmanagementsystem.service.HotelService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/hotels")
public class HotelController {

    private final HotelService hotelService;

    public HotelController(HotelService hotelService) {
        this.hotelService = hotelService;
    }

    @PostMapping
    public HotelResponse createNewHotel(@RequestBody @Valid CreateHotelRequest request) {
        return HotelResponse.from(hotelService.createHotel(request));
    }

    // Sorted by name so paging is deterministic: without an explicit sort the
    // database may return rows in a different order on each page request.
    @GetMapping
    public PageResponse<HotelResponse> getAllHotels(
            @PageableDefault(size = 20, sort = "name") Pageable pageable) {
        return PageResponse.from(
                hotelService.getAllHotels(pageable).map(HotelResponse::from));
    }

    @GetMapping("/{id}")
    public HotelResponse getHotel(@PathVariable Long id) {
        return HotelResponse.from(hotelService.getById(id));
    }

    @GetMapping("/suggestions")
    public ResponseEntity<List<HotelSuggestionResponse>> getSuggestions(@RequestParam String query) {
        return ResponseEntity.ok(hotelService.getSuggestions(query));
    }
}
package com.example.hotelmanagementsystem.controller;

import com.example.hotelmanagementsystem.dto.HotelSearchResponse;
import com.example.hotelmanagementsystem.service.SearchService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/search")
@RequiredArgsConstructor
public class SearchController {

    private final SearchService searchService;

    @GetMapping
    public List<HotelSearchResponse> search(
            @RequestParam String query,
            @RequestParam LocalDate checkIn,
            @RequestParam LocalDate checkOut
    ) {
        return searchService.search(query, checkIn, checkOut);
    }

}
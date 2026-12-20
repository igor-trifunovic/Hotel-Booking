package com.example.hotelmanagementsystem.controller;

import com.example.hotelmanagementsystem.dto.PageResponse;
import com.example.hotelmanagementsystem.dto.UserResponse;
import com.example.hotelmanagementsystem.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    // Sorted by id so paging is deterministic: without an explicit sort the
    // database may return rows in a different order on each page request.
    @GetMapping
    public PageResponse<UserResponse> getAllUsers(
            @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return PageResponse.from(
                userService.getAllUsers(pageable).map(UserResponse::from));
    }

}

package com.example.hotelmanagementsystem.service;

import com.example.hotelmanagementsystem.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class HotelStaffAccess {

    private final UserRepository users;

    public void requireMembership(String email, Long hotelId) {
        if (!users.isStaffAtHotel(email, hotelId)) {
            throw new SecurityException("Staff access to this hotel is forbidden.");
        }
    }
}

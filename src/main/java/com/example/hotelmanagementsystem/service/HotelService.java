package com.example.hotelmanagementsystem.service;

import com.example.hotelmanagementsystem.dto.CreateHotelRequest;
import com.example.hotelmanagementsystem.dto.HotelImageRequest;
import com.example.hotelmanagementsystem.dto.HotelSuggestionResponse;
import com.example.hotelmanagementsystem.model.Hotel;
import com.example.hotelmanagementsystem.model.HotelImage;
import com.example.hotelmanagementsystem.repository.HotelRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.NoSuchElementException;

@Service
public class HotelService {

    private final HotelRepository hotelRepository;

    public HotelService(HotelRepository hotelRepository) {
        this.hotelRepository = hotelRepository;
    }

    public Hotel createHotel(CreateHotelRequest request) {
        Hotel hotel = new Hotel();
        hotel.setName(request.name());
        hotel.setLocation(request.location());
        hotel.setDescription(request.description());
        hotel.setImageURL(request.imageURL());

        if (request.images() != null) {
            for (int i = 0; i < request.images().size(); i++) {
                HotelImageRequest source = request.images().get(i);
                HotelImage image = new HotelImage();
                image.setImageURL(source.imageURL());
                image.setSortOrder(source.sortOrder() != null ? source.sortOrder() : i);
                image.setHotel(hotel);
                hotel.getImages().add(image);
            }
        }

        return hotelRepository.save(hotel);
    }

    public Page<Hotel> getAllHotels(Pageable pageable) {
        return hotelRepository.findAll(pageable);
    }

    public Hotel getById(Long id) {
        return hotelRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Hotel not found."));
    }

    public List<HotelSuggestionResponse> getSuggestions(String query) {
        return hotelRepository
            .findByNameContainingIgnoreCaseOrLocationContainingIgnoreCase(query, query)
            .stream()
            .map(h -> new HotelSuggestionResponse(h.getId(), h.getName(), h.getLocation()))
            .toList();
    }

}
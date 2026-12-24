package com.example.hotelmanagementsystem.repository;

import com.example.hotelmanagementsystem.model.BedType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BedTypeRepository extends JpaRepository<BedType, Long> {

    Optional<BedType> findByHotelIdAndName(Long hotelId, String name);

    List<BedType> findByHotelIdAndIdIn(Long hotelId, List<Long> ids);
}

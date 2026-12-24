package com.example.hotelmanagementsystem.model;

import com.example.hotelmanagementsystem.enums.RoomType;
import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Getter @Setter
@NoArgsConstructor
@AllArgsConstructor
public class Room {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String roomNumber;

    @Enumerated(EnumType.STRING)
    private RoomType roomType;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "room_type_id", nullable = false)
    private com.example.hotelmanagementsystem.model.RoomType category;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal priceAdjustment;

    @Column(nullable = false)
    private int maxOccupancy;

    @Column(nullable = false)
    private int maxAdults;

    @Column(nullable = false)
    private int maxChildren;

    @Column(name = "price", nullable = false, precision = 10, scale = 2)
    private BigDecimal roomPrice;

    @ManyToOne
    @JoinColumn(name = "hotel_id")
    @JsonBackReference
    private Hotel hotel;

}
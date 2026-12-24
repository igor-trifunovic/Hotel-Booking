package com.example.hotelmanagementsystem.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "room_bed", uniqueConstraints = @UniqueConstraint(
        name = "uq_room_bed_room_type", columnNames = {"room_id", "bed_type_id"}
))
@Getter
@NoArgsConstructor(access = lombok.AccessLevel.PROTECTED)
public class RoomBed {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "hotel_id", nullable = false, updatable = false)
    private Long hotelId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "room_id", nullable = false, updatable = false)
    private Room room;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "bed_type_id", nullable = false, updatable = false)
    private BedType bedType;

    @Setter
    @Positive
    @Column(nullable = false)
    private int quantity;

    public RoomBed(Room room, BedType bedType, int quantity) {
        this.hotelId = room.getHotel().getId();
        this.room = room;
        this.bedType = bedType;
        this.quantity = quantity;
    }
}

package com.example.hotelmanagementsystem.repository;

import com.example.hotelmanagementsystem.enums.ReservationStatus;
import com.example.hotelmanagementsystem.model.Reservation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    @Query("""
        SELECT COUNT(r) > 0
        from Reservation r
        WHERE r.room.id = :roomId
        AND r.reservationStatus != :cancelledStatus
        AND r.checkOutDate > :checkIn
        AND r.checkInDate < :checkOut
    """)

    boolean existsConflictingReservation(
        @Param("roomId") Long roomId,
        @Param("checkIn") LocalDate checkIn,
        @Param("checkOut") LocalDate checkOut,
        @Param("cancelledStatus") ReservationStatus cancelledStatus
    );

    @Query("""
        SELECT COUNT(r) > 0
        FROM Reservation r
        WHERE r.room.id = :roomId
        AND r.reservationStatus != :cancelledStatus
        AND r.id != :excludeId
        AND r.checkOutDate > :checkIn
        AND r.checkInDate < :checkOut
    """)
    boolean hasConflictExcludingReservation(
        @Param("roomId") Long roomId,
        @Param("checkIn") LocalDate checkIn,
        @Param("checkOut") LocalDate checkOut,
        @Param("cancelledStatus") ReservationStatus cancelledStatus,
        @Param("excludeId") Long excludeId
    );

    List<Reservation> findByRoomHotelId(Long hotelId);

    @EntityGraph(attributePaths = {"room", "user"})
    @Query("""
            SELECT r FROM Reservation r
            WHERE r.room.hotel.id = :hotelId
              AND r.reservationStatus <> :excludedStatus
            ORDER BY r.checkInDate DESC, r.id DESC
            """)
    Page<Reservation> findActiveByHotel(@Param("hotelId") Long hotelId,
                                        @Param("excludedStatus") ReservationStatus excludedStatus,
                                        Pageable pageable);

    List<Reservation> findByUserEmail(String email);

}
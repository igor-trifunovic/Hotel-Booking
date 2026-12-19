package com.example.hotelmanagementsystem.repository;

import com.example.hotelmanagementsystem.enums.ReservationStatus;
import com.example.hotelmanagementsystem.model.Room;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface RoomRepository extends JpaRepository<Room, Long> {

    List<Room> findByHotelId(Long hotelId);

    // Takes an InnoDB row lock on the room (SELECT ... FOR UPDATE) that is held for
    // the rest of the calling transaction, so bookings for the same room serialise.
    //
    // Under REPEATABLE READ, take this lock before the first consistent read.
    // A locking read creates no
    // consistent-read snapshot, so the plain SELECT that follows establishes the
    // snapshot afterwards and therefore sees what the previous lock holder committed.
    // A plain read before taking the lock would pin an older snapshot and
    // the overlap check would miss the row that was just inserted.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM Room r WHERE r.id = :id")
    Optional<Room> findByIdForUpdate(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM Room r WHERE r.id = :roomId AND r.hotel.id = :hotelId")
    Optional<Room> findHotelRoomForUpdate(@Param("roomId") Long roomId, @Param("hotelId") Long hotelId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT r FROM Room r
            WHERE r.id = (SELECT booking.room.id FROM Reservation booking WHERE booking.id = :reservationId)
            """)
    Optional<Room> findReservationRoomForUpdate(@Param("reservationId") Long reservationId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT r FROM Room r
            WHERE r.hotel.id = :hotelId
            AND r.id = (SELECT booking.room.id FROM Reservation booking WHERE booking.id = :reservationId)
            """)
    Optional<Room> findHotelReservationRoomForUpdate(@Param("hotelId") Long hotelId,
                                                     @Param("reservationId") Long reservationId);

    @Query("""
        SELECT r FROM Room r
        WHERE r.hotel.id IN :hotelIds
        AND NOT EXISTS (
            SELECT res FROM Reservation res
            WHERE res.room = r
            AND res.reservationStatus != :cancelledStatus
            AND res.checkOutDate > :checkIn
            AND res.checkInDate < :checkOut
        )
    """)

    List<Room> findAvailableRoomsForHotels(
        @Param("hotelIds") List<Long> hotelIds,
        @Param("checkIn")LocalDate checkIn,
        @Param("checkOut") LocalDate checkOut,
        @Param("cancelledStatus") ReservationStatus cancelledStatus
    );

}
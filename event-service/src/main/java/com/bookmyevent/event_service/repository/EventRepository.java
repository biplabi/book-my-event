package com.bookmyevent.event_service.repository;

import com.bookmyevent.event_service.entity.Event;
import com.bookmyevent.event_service.enums.EventStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface EventRepository extends JpaRepository<Event, Long> {
    Optional<Event> findByName(String name);

    List<Event> findByStatus(EventStatus status);

    Optional<Event> findByIdAndStatus(Long id, EventStatus status);

    long countByArtists_Id(Long artistId);

    @Modifying
    @Query(value = """
            UPDATE event_ticket_types 
            SET available_seat_count = available_seat_count - :qty 
            WHERE event_id = :eventId 
            AND type = :type 
            AND available_seat_count >= :qty
            """, nativeQuery = true)
    int decreaseAvailableSeats(@Param("eventId") Long eventId,
                               @Param("type") String type,
                               @Param("qty") int qty);

    @Modifying
    @Query(value = """
            UPDATE event_ticket_types
            SET available_seat_count = available_seat_count + :qty
            where event_id = :eventId
            AND type = :type
            AND (available_seat_count + :qty) <= seat_count
            """, nativeQuery = true)
    int increaseAvailableSeats(@Param("eventId") Long eventId,
                               @Param("type") String type,
                               @Param("qty") int qty);
}

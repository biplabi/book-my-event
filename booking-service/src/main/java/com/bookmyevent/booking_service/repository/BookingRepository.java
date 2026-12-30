package com.bookmyevent.booking_service.repository;

import com.bookmyevent.booking_service.entity.Booking;
import com.bookmyevent.booking_service.enums.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Long> {
    List<Booking> findAllByOrderByCreatedAtDesc();

    @Modifying
    @Transactional
    @Query(value = """
            update Booking b
            set b.status = :to
            where b.id = :id
            and b.status = :from
            """)
    int changeStatus(@Param("id") Long id, @Param("from") BookingStatus from, @Param("to") BookingStatus to);
}

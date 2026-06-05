package com.badmintonhub.adapter.out.persistence.bookingserviceitem;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

interface BookingServiceItemJpaRepository extends JpaRepository<BookingServiceItemJpaEntity, UUID> {
}

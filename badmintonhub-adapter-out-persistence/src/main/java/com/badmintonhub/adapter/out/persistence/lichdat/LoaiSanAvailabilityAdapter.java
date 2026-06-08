package com.badmintonhub.adapter.out.persistence.lichdat;

import com.badmintonhub.application.lichdat.port.out.LoaiSanAvailabilityPort;
import com.badmintonhub.domain.loaisan.LoaiSanId;
import org.springframework.stereotype.Repository;

@Repository
class LoaiSanAvailabilityAdapter implements LoaiSanAvailabilityPort {

    private static final String SAN_SONG_STATUS = "SAN_SONG";

    private final LoaiSanJpaRepository loaisanJpaRepository;

    LoaiSanAvailabilityAdapter(final LoaiSanJpaRepository loaisanJpaRepository) {
        this.loaisanJpaRepository = loaisanJpaRepository;
    }

    @Override
    public boolean isLoaiSanAvailable(final LoaiSanId loaisanId) {
        return loaisanJpaRepository.existsByIdAndStatus(loaisanId.value(), SAN_SONG_STATUS);
    }
}



package com.badmintonhub.adapter.out.persistence.khuyenmai;

import com.badmintonhub.application.khuyenmai.port.out.KhuyenMaiRepository;
import com.badmintonhub.domain.khuyenmai.KhuyenMai;
import com.badmintonhub.domain.khuyenmai.KhuyenMaiId;
import com.badmintonhub.domain.shared.Money;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Repository
class KhuyenMaiRepositoryAdapter implements KhuyenMaiRepository {

    private final KhuyenMaiJpaRepository repository;

    KhuyenMaiRepositoryAdapter(final KhuyenMaiJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<KhuyenMai> findByCode(final String code) {
        return repository.findByCode(code)
                .map(entity -> new KhuyenMai(new KhuyenMaiId(entity.getId()),
                        entity.getCode(),
                        entity.getLoaiGiamGia(),
                        Money.of(entity.getDiscountValue()),
                        entity.getRemainingQuantity(),
                        entity.getExpiredAt(),
                        entity.getStatus()));
    }

    @Override
    @Transactional
    public boolean consumeIfAvailable(final KhuyenMaiId khuyenmaiId) {
        return repository.consumeIfAvailable(khuyenmaiId.value()) == 1;
    }
}


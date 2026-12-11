package com.badmintonhub.application.lichdat.port.out;

import com.badmintonhub.domain.lichdat.LichDat;
import com.badmintonhub.domain.lichdat.LichDatId;
import com.badmintonhub.domain.loaisan.LoaiSanId;
import com.badmintonhub.domain.shared.TimeRange;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface LichDatRepository {

    boolean existsOverlappingLichDat(LoaiSanId loaisanId, TimeRange timeRange);

    boolean existsOverlappingLichDatExcluding(LoaiSanId loaisanId, TimeRange timeRange, LichDatId excludeLichDatId);

    Optional<LichDat> findById(LichDatId lichdatId);

    LichDat save(LichDat lichdat);

    /**
     * Đơn online còn ở trạng thái CHO_COC và được tạo trước {@code cutoff} (đã quá hạn chuyển khoản cọc).
     */
    default List<LichDat> findAwaitingDepositCreatedBefore(final LocalDateTime cutoff) {
        return List.of();
    }
}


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

    /**
     * Đọc đơn để sửa: giữ khóa dòng tới hết transaction và luôn trả dữ liệu mới nhất, nên hai thao tác cùng lúc trên
     * một đơn phải lần lượt thay vì ghi đè nhau. Chỉ gọi trong transaction ghi.
     */
    Optional<LichDat> findByIdForUpdate(LichDatId lichdatId);

    LichDat save(LichDat lichdat);

    /**
     * Đơn online còn ở trạng thái CHO_COC và được tạo trước {@code cutoff} (đã quá hạn chuyển khoản cọc).
     */
    default List<LichDat> findAwaitingDepositCreatedBefore(final LocalDateTime cutoff) {
        return List.of();
    }
}


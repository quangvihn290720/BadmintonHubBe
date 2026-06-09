package com.badmintonhub.adapter.out.persistence.lichdat;

import com.badmintonhub.domain.lichdat.LichDat;
import com.badmintonhub.domain.lichdat.LichDatId;
import com.badmintonhub.domain.loaisan.LoaiSanId;
import com.badmintonhub.domain.khachhang.KhachHangId;
import com.badmintonhub.domain.nhanvien.NhanVienId;
import com.badmintonhub.domain.khuyenmai.KhuyenMaiId;
import com.badmintonhub.domain.shared.Money;
import com.badmintonhub.domain.shared.TimeRange;

public class LichDatPersistenceMapper {

    LichDatJpaEntity toEntity(final LichDat lichdat) {
        final LichDatJpaEntity entity = new LichDatJpaEntity();
        entity.setId(lichdat.getId().value());
        entity.setLichDatCode(lichdat.getLichDatCode());
        entity.setKhachHangId(lichdat.getKhachHangId() == null ? null : lichdat.getKhachHangId().value());
        entity.setNhanVienId(lichdat.getNhanVienId().value());
        entity.setLoaiSanId(lichdat.getLoaiSanId().value());
        entity.setKhuyenMaiId(lichdat.getKhuyenMaiId() == null ? null : lichdat.getKhuyenMaiId().value());
        entity.setKhungGioId(lichdat.getKhungGioId());
        entity.setHeSoGiaSnapshot(lichdat.getHeSoGiaSnapshot());
        entity.setStartTime(lichdat.getTimeRange().startTime());
        entity.setEndTime(lichdat.getTimeRange().endTime());
        entity.setActualEndTime(lichdat.getActualEndTime());
        entity.setDepositAmount(lichdat.getDepositAmount().amount());
        entity.setLoaiSanAmount(lichdat.getLoaiSanAmount().amount());
        entity.setOvertimeAmount(lichdat.getOvertimeAmount().amount());
        entity.setServiceAmount(lichdat.getServiceAmount().amount());
        entity.setDiscountAmount(lichdat.getDiscountAmount().amount());
        entity.setFinalAmount(lichdat.getFinalAmount().amount());
        entity.setStatus(lichdat.getStatus());
        entity.setCancelledReason(lichdat.getCancelledReason());
        return entity;
    }

    LichDat toDomain(final LichDatJpaEntity entity) {
        return LichDat.restore(
                new LichDatId(entity.getId()),
                entity.getLichDatCode(),
                entity.getKhachHangId() == null ? null : new KhachHangId(entity.getKhachHangId()),
                new NhanVienId(entity.getNhanVienId()),
                new LoaiSanId(entity.getLoaiSanId()),
                new TimeRange(entity.getStartTime(), entity.getEndTime()),
                entity.getActualEndTime(),
                Money.of(entity.getDepositAmount()),
                Money.of(entity.getLoaiSanAmount()),
                Money.of(entity.getOvertimeAmount()),
                Money.of(entity.getServiceAmount()),
                Money.of(entity.getDiscountAmount()),
                Money.of(entity.getFinalAmount()),
                entity.getStatus(),
                entity.getCancelledReason(),
                entity.getKhuyenMaiId() == null ? null : new KhuyenMaiId(entity.getKhuyenMaiId()),
                entity.getKhungGioId(),
                entity.getHeSoGiaSnapshot()
        );
    }
}


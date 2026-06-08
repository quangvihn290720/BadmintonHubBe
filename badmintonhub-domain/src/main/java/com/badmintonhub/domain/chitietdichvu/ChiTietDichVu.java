package com.badmintonhub.domain.chitietdichvu;

import com.badmintonhub.domain.lichdat.LichDatId;
import com.badmintonhub.domain.dichvu.DichVuId;
import com.badmintonhub.domain.shared.BusinessException;
import com.badmintonhub.domain.shared.ErrorCode;
import com.badmintonhub.domain.shared.Money;

import java.util.Objects;

public class ChiTietDichVu {

    private final ChiTietDichVuId id;
    private final LichDatId lichdatId;
    private final DichVuId dichVuId;
    private final int quantity;
    private final Money unitPrice;
    private final String note;

    private ChiTietDichVu(
            final ChiTietDichVuId id,
            final LichDatId lichdatId,
            final DichVuId dichVuId,
            final int quantity,
            final Money unitPrice,
            final String note
    ) {
        this.id = Objects.requireNonNull(id);
        this.lichdatId = Objects.requireNonNull(lichdatId);
        this.dichVuId = Objects.requireNonNull(dichVuId);
        if (quantity <= 0) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Quantity must be positive");
        }
        this.quantity = quantity;
        this.unitPrice = Objects.requireNonNull(unitPrice);
        this.note = note;
    }

    public static ChiTietDichVu create(
            final LichDatId lichdatId,
            final DichVuId dichVuId,
            final int quantity,
            final Money unitPrice,
            final String note
    ) {
        return new ChiTietDichVu(ChiTietDichVuId.newId(), lichdatId, dichVuId, quantity, unitPrice, note);
    }

    public Money lineTotal() {
        return unitPrice.multiply(java.math.BigDecimal.valueOf(quantity));
    }

    public ChiTietDichVuId getId() {
        return id;
    }

    public LichDatId getLichDatId() {
        return lichdatId;
    }

    public DichVuId getDichVuId() {
        return dichVuId;
    }

    public int getQuantity() {
        return quantity;
    }

    public Money getUnitPrice() {
        return unitPrice;
    }

    public String getNote() {
        return note;
    }
}


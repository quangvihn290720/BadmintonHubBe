package com.badmintonhub.domain.lichdat.state;

import com.badmintonhub.domain.lichdat.TrangThaiLichDat;
import com.badmintonhub.domain.shared.BusinessException;
import com.badmintonhub.domain.shared.ErrorCode;

/**
 * State pattern cho vòng đời LichDat (CHO_COC -> DA_COC -> DANG_CHOI -> HOAN_THANH, hoặc -> DA_HUY). Mỗi trạng thái tự
 * quyết định hành vi nào hợp lệ và trạng thái kế tiếp là gì; aggregate {@code LichDat} chỉ ủy quyền (delegate) thay vì
 * rẽ nhánh if/else theo enum.
 */
public interface LichDatState {

    TrangThaiLichDat status();

    default TrangThaiLichDat confirmDeposit() {
        throw invalid("Only pending lichdat can be deposited");
    }

    default TrangThaiLichDat checkIn() {
        throw invalid("Only deposited lichdat can be checked in");
    }

    default void ensureCanAddService() {
        throw invalid("Only playing lichdat can add service items");
    }

    default TrangThaiLichDat complete() {
        throw invalid("Only playing lichdat can be completed");
    }

    default void ensureCanApplyKhuyenMai() {
        throw invalid("KhuyenMai can only be applied to active lichdat");
    }

    default void ensureCanReschedule() {
        throw invalid("Only deposited lichdat can be rescheduled");
    }

    TrangThaiLichDat cancel();

    default boolean isActive() {
        return false;
    }

    static BusinessException invalid(final String message) {
        return new BusinessException(ErrorCode.VALIDATION_ERROR, message);
    }

    static LichDatState of(final TrangThaiLichDat status) {
        return switch (status) {
            case CHO_COC -> ChoCocState.INSTANCE;
            case DA_COC -> DaCocState.INSTANCE;
            case DANG_CHOI -> DangChoiState.INSTANCE;
            case HOAN_THANH -> HoanThanhState.INSTANCE;
            case DA_HUY -> DaHuyState.INSTANCE;
        };
    }
}

package com.badmintonhub.adapter.out.persistence.query;

import com.badmintonhub.application.query.port.out.FrontendQueryRepository;
import com.badmintonhub.application.query.result.LichDatDetailResult;
import com.badmintonhub.application.query.result.ChiTietDichVuSummaryResult;
import com.badmintonhub.application.query.result.LoaiSanSummaryResult;
import com.badmintonhub.application.query.result.ThanhToanSummaryResult;
import com.badmintonhub.application.query.result.KhuyenMaiSummaryResult;
import com.badmintonhub.application.query.result.ScheduleLichDatResult;
import com.badmintonhub.application.query.result.DichVuSummaryResult;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Component("frontendQueryRepositoryAdapter")
class FrontendQueryRepositoryAdapter implements FrontendQueryRepository {

    private final NamedParameterJdbcTemplate jdbcTemplate;

    FrontendQueryRepositoryAdapter(final NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public List<LoaiSanSummaryResult> listLoaiSans() {
        return jdbcTemplate.query("""
                select id, code, base_price_per_hour, location_note, status
                from loaisans
                where status = 'SAN_SONG'
                order by code
                """, Map.of(), (rs, rowNum) -> new LoaiSanSummaryResult(
                rs.getObject("id", UUID.class),
                rs.getString("code"),
                rs.getBigDecimal("base_price_per_hour"),
                rs.getString("location_note"),
                rs.getString("status")
        ));
    }

    @Override
    public List<DichVuSummaryResult> listDichVus() {
        return jdbcTemplate.query("""
                select id, name, type, price, stock_quantity, status
                from dich_vu
                where status = 'ACTIVE'
                order by type, name
                """, Map.of(), (rs, rowNum) -> new DichVuSummaryResult(
                rs.getObject("id", UUID.class),
                rs.getString("name"),
                rs.getString("type"),
                rs.getBigDecimal("price"),
                rs.getInt("stock_quantity"),
                rs.getString("status")
        ));
    }

    @Override
    public List<KhuyenMaiSummaryResult> listAvailableKhuyenMais() {
        return jdbcTemplate.query("""
                select id, code, discount_type, discount_value, remaining_quantity, expired_at, status
                from khuyenmais
                where status = 'ACTIVE'
                  and remaining_quantity > 0
                  and expired_at > current_timestamp
                order by expired_at, code
                """, Map.of(), (rs, rowNum) -> new KhuyenMaiSummaryResult(
                rs.getObject("id", UUID.class),
                rs.getString("code"),
                rs.getString("discount_type"),
                rs.getBigDecimal("discount_value"),
                rs.getInt("remaining_quantity"),
                rs.getTimestamp("expired_at").toLocalDateTime(),
                rs.getString("status")
        ));
    }

    @Override
    public Optional<LichDatDetailResult> findLichDatDetail(final UUID lichdatId) {
        final List<LichDatDetailResult> results = jdbcTemplate.query("""
                select id, lichdat_code, khachhang_id, nhanvien_id, loaisan_id, khuyenmai_id,
                       start_time, end_time, actual_end_time, deposit_amount, loaisan_amount,
                       overtime_amount, service_amount, discount_amount, final_amount,
                       status, cancelled_reason
                from lichdats
                where id = :lichdatId
                """, Map.of("lichdatId", lichdatId), (rs, rowNum) -> new LichDatDetailResult(
                rs.getObject("id", UUID.class),
                rs.getString("lichdat_code"),
                rs.getObject("khachhang_id", UUID.class),
                rs.getObject("nhanvien_id", UUID.class),
                rs.getObject("loaisan_id", UUID.class),
                rs.getObject("khuyenmai_id", UUID.class),
                rs.getTimestamp("start_time").toLocalDateTime(),
                rs.getTimestamp("end_time").toLocalDateTime(),
                rs.getTimestamp("actual_end_time") == null
                        ? null
                        : rs.getTimestamp("actual_end_time").toLocalDateTime(),
                rs.getBigDecimal("deposit_amount"),
                rs.getBigDecimal("loaisan_amount"),
                rs.getBigDecimal("overtime_amount"),
                rs.getBigDecimal("service_amount"),
                rs.getBigDecimal("discount_amount"),
                rs.getBigDecimal("final_amount"),
                rs.getString("status"),
                rs.getString("cancelled_reason"),
                List.of(),
                List.of()
        ));
        return results.stream().findFirst().map(detail -> new LichDatDetailResult(
                detail.id(), detail.lichdatCode(), detail.khachhangId(), detail.nhanvienId(),
                detail.loaisanId(), detail.khuyenmaiId(), detail.startTime(), detail.endTime(),
                detail.actualEndTime(), detail.depositAmount(), detail.loaisanAmount(),
                detail.overtimeAmount(), detail.serviceAmount(), detail.discountAmount(),
                detail.finalAmount(), detail.status(), detail.cancelledReason(),
                dichVusByLichDatIds(List.of(lichdatId)).getOrDefault(lichdatId, List.of()),
                thanhtoans(lichdatId)
        ));
    }

    @Override
    public List<ScheduleLichDatResult> schedule(final LocalDate date) {
        final List<ScheduleRow> rows = jdbcTemplate.query("""
                        select b.id, b.lichdat_code, b.loaisan_id, c.code as loaisan_code,
                               b.start_time, b.end_time, b.status, b.deposit_amount, b.khachhang_id,
                               cust.full_name as khachhang_name, cust.phone_number as khachhang_phone,
                               b.actual_end_time, b.loaisan_amount, b.overtime_amount, b.service_amount,
                               b.discount_amount, b.final_amount, b.created_at
                        from lichdats b
                        join loaisans c on c.id = b.loaisan_id
                        left join khachhangs cust on cust.id = b.khachhang_id
                        where b.start_time < :endOfDay
                          and b.end_time >= :startOfDay
                          and b.status in ('CHO_COC', 'DA_COC', 'DANG_CHOI', 'HOAN_THANH')
                        order by c.code, b.start_time
                        """, Map.of("startOfDay", date.atStartOfDay(), "endOfDay", date.plusDays(1).atStartOfDay()),
                this::mapScheduleRow);

        final List<UUID> lichdatIds = rows.stream().map(ScheduleRow::id).toList();
        final Map<UUID, List<ChiTietDichVuSummaryResult>> dichVuMap = dichVusByLichDatIds(lichdatIds);

        return rows.stream()
                .map(row -> new ScheduleLichDatResult(
                        row.id(), row.lichdatCode(), row.loaisanId(), row.loaisanCode(),
                        row.startTime(), row.endTime(), row.status(), row.depositAmount(),
                        row.khachhangId(), row.khachhangName(), row.khachhangPhone(),
                        row.actualEndTime(), row.loaisanAmount(), row.overtimeAmount(),
                        row.serviceAmount(), row.discountAmount(), row.finalAmount(),
                        dichVuMap.getOrDefault(row.id(), List.of()),
                        row.createdAt()
                ))
                .toList();
    }

    @Override
    public List<ScheduleLichDatResult> listLichDatsByKhachHang(final UUID khachhangId) {
        final List<ScheduleRow> rows = jdbcTemplate.query("""
                select b.id, b.lichdat_code, b.loaisan_id, c.code as loaisan_code,
                       b.start_time, b.end_time, b.status, b.deposit_amount, b.khachhang_id,
                       cust.full_name as khachhang_name, cust.phone_number as khachhang_phone,
                       b.actual_end_time, b.loaisan_amount, b.overtime_amount, b.service_amount,
                       b.discount_amount, b.final_amount, b.created_at
                from lichdats b
                join loaisans c on c.id = b.loaisan_id
                left join khachhangs cust on cust.id = b.khachhang_id
                where b.khachhang_id = :khachhangId
                order by b.start_time desc
                limit 100
                """, Map.of("khachhangId", khachhangId), this::mapScheduleRow);

        final List<UUID> lichdatIds = rows.stream().map(ScheduleRow::id).toList();
        final Map<UUID, List<ChiTietDichVuSummaryResult>> dichVuMap = dichVusByLichDatIds(lichdatIds);

        return rows.stream()
                .map(row -> new ScheduleLichDatResult(
                        row.id(), row.lichdatCode(), row.loaisanId(), row.loaisanCode(),
                        row.startTime(), row.endTime(), row.status(), row.depositAmount(),
                        row.khachhangId(), row.khachhangName(), row.khachhangPhone(),
                        row.actualEndTime(), row.loaisanAmount(), row.overtimeAmount(),
                        row.serviceAmount(), row.discountAmount(), row.finalAmount(),
                        dichVuMap.getOrDefault(row.id(), List.of()),
                        row.createdAt()
                ))
                .toList();
    }

    private ScheduleRow mapScheduleRow(final java.sql.ResultSet rs, final int rowNum) throws java.sql.SQLException {
        return new ScheduleRow(
                rs.getObject("id", UUID.class),
                rs.getString("lichdat_code"),
                rs.getObject("loaisan_id", UUID.class),
                rs.getString("loaisan_code"),
                rs.getTimestamp("start_time").toLocalDateTime(),
                rs.getTimestamp("end_time").toLocalDateTime(),
                rs.getString("status"),
                rs.getBigDecimal("deposit_amount"),
                rs.getObject("khachhang_id", UUID.class),
                rs.getString("khachhang_name"),
                rs.getString("khachhang_phone"),
                rs.getTimestamp("actual_end_time") == null
                        ? null
                        : rs.getTimestamp("actual_end_time").toLocalDateTime(),
                rs.getBigDecimal("loaisan_amount"),
                rs.getBigDecimal("overtime_amount"),
                rs.getBigDecimal("service_amount"),
                rs.getBigDecimal("discount_amount"),
                rs.getBigDecimal("final_amount"),
                rs.getTimestamp("created_at") == null ? null : rs.getTimestamp("created_at").toLocalDateTime()
        );
    }

    private Map<UUID, List<ChiTietDichVuSummaryResult>> dichVusByLichDatIds(final List<UUID> lichdatIds) {
        if (lichdatIds.isEmpty()) {
            return Map.of();
        }
        final Map<UUID, List<ChiTietDichVuSummaryResult>> grouped = new HashMap<>();
        jdbcTemplate.query("""
                select bsi.lichdat_id, bsi.dich_vu_id, si.name, bsi.quantity, bsi.unit_price,
                       bsi.quantity * bsi.unit_price as line_total
                from chi_tiet_dich_vu bsi
                join dich_vu si on si.id = bsi.dich_vu_id
                where bsi.lichdat_id in (:lichdatIds)
                order by bsi.lichdat_id, bsi.created_at
                """, Map.of("lichdatIds", lichdatIds), (rs, rowNum) -> {
            final UUID lichdatId = rs.getObject("lichdat_id", UUID.class);
            grouped.computeIfAbsent(lichdatId, ignored -> new ArrayList<>()).add(new ChiTietDichVuSummaryResult(
                    rs.getObject("dich_vu_id", UUID.class),
                    rs.getString("name"),
                    rs.getInt("quantity"),
                    rs.getBigDecimal("unit_price"),
                    rs.getBigDecimal("line_total")
            ));
            return null;
        });
        return grouped;
    }

    private List<ThanhToanSummaryResult> thanhtoans(final UUID lichdatId) {
        return jdbcTemplate.query("""
                select id, thanhtoan_type, thanhtoan_method, amount, status, paid_at
                from thanhtoans
                where lichdat_id = :lichdatId
                order by paid_at
                """, Map.of("lichdatId", lichdatId), (rs, rowNum) -> new ThanhToanSummaryResult(
                rs.getObject("id", UUID.class),
                rs.getString("thanhtoan_type"),
                rs.getString("thanhtoan_method"),
                rs.getBigDecimal("amount"),
                rs.getString("status"),
                rs.getTimestamp("paid_at").toLocalDateTime()
        ));
    }

    private record ScheduleRow(UUID id, String lichdatCode, UUID loaisanId, String loaisanCode,
                               java.time.LocalDateTime startTime, java.time.LocalDateTime endTime,
                               String status, java.math.BigDecimal depositAmount, UUID khachhangId,
                               String khachhangName, String khachhangPhone,
                               java.time.LocalDateTime actualEndTime, java.math.BigDecimal loaisanAmount,
                               java.math.BigDecimal overtimeAmount, java.math.BigDecimal serviceAmount,
                               java.math.BigDecimal discountAmount, java.math.BigDecimal finalAmount,
                               java.time.LocalDateTime createdAt) {
    }
}

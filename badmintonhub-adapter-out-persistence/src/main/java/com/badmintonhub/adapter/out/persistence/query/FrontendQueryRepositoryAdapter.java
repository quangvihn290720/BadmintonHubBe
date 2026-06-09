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
                rs.getTimestamp("actual_end_time") == null ? null : rs.getTimestamp("actual_end_time").toLocalDateTime(),
                rs.getBigDecimal("deposit_amount"),
                rs.getBigDecimal("loaisan_amount"),
                rs.getBigDecimal("overtime_amount"),
                rs.getBigDecimal("service_amount"),
                rs.getBigDecimal("discount_amount"),
                rs.getBigDecimal("final_amount"),
                rs.getString("status"),
                rs.getString("cancelled_reason"),
                dichVus(lichdatId),
                thanhtoans(lichdatId)
        ));
        return results.stream().findFirst();
    }

    @Override
    public List<ScheduleLichDatResult> schedule(final LocalDate date) {
        return jdbcTemplate.query("""
                select b.id, b.lichdat_code, b.loaisan_id, c.code as loaisan_code,
                       b.start_time, b.end_time, b.status, b.deposit_amount, b.khachhang_id,
                       cust.full_name as khachhang_name, cust.phone_number as khachhang_phone,
                       b.actual_end_time, b.loaisan_amount, b.overtime_amount, b.service_amount,
                       b.discount_amount, b.final_amount
                from lichdats b
                join loaisans c on c.id = b.loaisan_id
                left join khachhangs cust on cust.id = b.khachhang_id
                where b.start_time < :endOfDay
                  and b.end_time >= :startOfDay
                  and b.status in ('DA_COC', 'DA_COC', 'DANG_CHOI', 'HOAN_THANH')
                order by c.code, b.start_time
                """, Map.of("startOfDay", date.atStartOfDay(), "endOfDay", date.plusDays(1).atStartOfDay()),
                (rs, rowNum) -> new ScheduleLichDatResult(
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
                        rs.getTimestamp("actual_end_time") == null ? null : rs.getTimestamp("actual_end_time").toLocalDateTime(),
                        rs.getBigDecimal("loaisan_amount"),
                        rs.getBigDecimal("overtime_amount"),
                        rs.getBigDecimal("service_amount"),
                        rs.getBigDecimal("discount_amount"),
                        rs.getBigDecimal("final_amount"),
                        dichVus(rs.getObject("id", UUID.class))
                ));
    }

    private List<ChiTietDichVuSummaryResult> dichVus(final UUID lichdatId) {
        return jdbcTemplate.query("""
                select bsi.dich_vu_id, si.name, bsi.quantity, bsi.unit_price,
                       bsi.quantity * bsi.unit_price as line_total
                from chi_tiet_dich_vu bsi
                join dich_vu si on si.id = bsi.dich_vu_id
                where bsi.lichdat_id = :lichdatId
                order by bsi.created_at
                """, Map.of("lichdatId", lichdatId), (rs, rowNum) -> new ChiTietDichVuSummaryResult(
                rs.getObject("dich_vu_id", UUID.class),
                rs.getString("name"),
                rs.getInt("quantity"),
                rs.getBigDecimal("unit_price"),
                rs.getBigDecimal("line_total")
        ));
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
}



package com.badmintonhub.config;

import com.badmintonhub.application.lichdat.command.CreateLichDatCommand;
import com.badmintonhub.application.lichdat.command.AddChiTietDichVuCommand;
import com.badmintonhub.application.lichdat.command.ApplyKhuyenMaiCommand;
import com.badmintonhub.application.lichdat.command.CancelLichDatCommand;
import com.badmintonhub.application.lichdat.command.CheckInLichDatCommand;
import com.badmintonhub.application.lichdat.command.CheckOutLichDatCommand;
import com.badmintonhub.application.admin.port.in.AdminManagementUseCase;
import com.badmintonhub.application.admin.port.out.AdminManagementRepository;
import com.badmintonhub.application.admin.port.out.PasswordHashPort;
import com.badmintonhub.application.admin.result.AdminLoaiSanResult;
import com.badmintonhub.application.admin.result.AdminNhanVienResult;
import com.badmintonhub.application.admin.result.AdminKhuyenMaiResult;
import com.badmintonhub.application.admin.result.AdminDichVuResult;
import com.badmintonhub.application.admin.service.AdminManagementApplicationService;
import com.badmintonhub.application.audit.port.out.AuditLogPort;
import com.badmintonhub.application.lichdat.port.in.AddChiTietDichVuUseCase;
import com.badmintonhub.application.lichdat.port.in.ApplyKhuyenMaiUseCase;
import com.badmintonhub.application.lichdat.port.in.CancelLichDatUseCase;
import com.badmintonhub.application.lichdat.port.in.CheckInLichDatUseCase;
import com.badmintonhub.application.lichdat.port.in.CheckOutLichDatUseCase;
import com.badmintonhub.application.lichdat.port.in.CreateLichDatUseCase;
import com.badmintonhub.application.lichdat.port.out.LichDatCodeGenerator;
import com.badmintonhub.application.lichdat.port.out.LichDatEventPublisher;
import com.badmintonhub.application.lichdat.port.out.LichDatRepository;
import com.badmintonhub.application.lichdat.port.out.LichDatSlotLockPort;
import com.badmintonhub.application.lichdat.port.out.LoaiSanAvailabilityPort;
import com.badmintonhub.application.lichdat.result.AddChiTietDichVuResult;
import com.badmintonhub.application.lichdat.result.ApplyKhuyenMaiResult;
import com.badmintonhub.application.lichdat.result.TrangThaiLichDatResult;
import com.badmintonhub.application.lichdat.result.CancelLichDatResult;
import com.badmintonhub.application.lichdat.result.CheckOutLichDatResult;
import com.badmintonhub.application.lichdat.result.CreateLichDatResult;
import com.badmintonhub.application.lichdat.service.LichDatKhuyenMaiCancellationApplicationService;
import com.badmintonhub.application.lichdat.service.LichDatLifecycleApplicationService;
import com.badmintonhub.application.lichdat.service.LichDatApplicationService;
import com.badmintonhub.application.chitietdichvu.port.out.ChiTietDichVuRepository;
import com.badmintonhub.application.loaisan.port.out.LoaiSanPricingPort;
import com.badmintonhub.application.khachhang.port.in.KhachHangManagementUseCase;
import com.badmintonhub.application.khachhang.port.out.KhachHangManagementRepository;
import com.badmintonhub.application.khachhang.result.KhachHangResult;
import com.badmintonhub.application.khachhang.service.KhachHangManagementApplicationService;
import com.badmintonhub.application.thanhtoan.port.out.ThanhToanRepository;
import com.badmintonhub.application.khunggio.port.in.KhungGioManagementUseCase;
import com.badmintonhub.application.khunggio.port.out.KhungGioManagementRepository;
import com.badmintonhub.application.khunggio.result.KhungGioResult;
import com.badmintonhub.application.khunggio.service.KhungGioManagementApplicationService;
import com.badmintonhub.application.khuyenmai.port.out.KhuyenMaiRepository;
import com.badmintonhub.application.query.port.in.GetLichDatDetailUseCase;
import com.badmintonhub.application.query.port.in.GetScheduleUseCase;
import com.badmintonhub.application.query.port.in.ListAvailableKhuyenMaisUseCase;
import com.badmintonhub.application.query.port.in.ListLoaiSansUseCase;
import com.badmintonhub.application.query.port.in.ListDichVusUseCase;
import com.badmintonhub.application.query.port.out.FrontendQueryRepository;
import com.badmintonhub.application.query.result.LichDatDetailResult;
import com.badmintonhub.application.query.result.LoaiSanSummaryResult;
import com.badmintonhub.application.query.result.KhuyenMaiSummaryResult;
import com.badmintonhub.application.query.result.ScheduleLichDatResult;
import com.badmintonhub.application.query.result.DichVuSummaryResult;
import com.badmintonhub.application.query.service.FrontendQueryApplicationService;
import com.badmintonhub.application.report.port.in.GetDailyRevenueReportUseCase;
import com.badmintonhub.application.report.port.out.RevenueReportRepository;
import com.badmintonhub.application.report.result.DailyRevenueReportResult;
import com.badmintonhub.application.report.service.DailyRevenueReportApplicationService;
import com.badmintonhub.application.dichvu.port.out.DichVuRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Configuration
class LichDatApplicationConfiguration {

    @Bean
    LichDatApplicationService lichdatApplicationService(
            final LichDatRepository lichdatRepository,
            final LoaiSanAvailabilityPort loaisanAvailabilityPort,
            final LichDatCodeGenerator lichdatCodeGenerator,
            final LichDatSlotLockPort lichdatSlotLockPort,
            final LichDatEventPublisher lichdatEventPublisher,
            final ThanhToanRepository thanhtoanRepository
    ) {
        return new LichDatApplicationService(
                lichdatRepository,
                loaisanAvailabilityPort,
                lichdatCodeGenerator,
                lichdatSlotLockPort,
                lichdatEventPublisher,
                thanhtoanRepository
        );
    }

    @Bean
    LichDatLifecycleApplicationService lichdatLifecycleApplicationService(
            final LichDatRepository lichdatRepository,
            final DichVuRepository dichVuRepository,
            final ChiTietDichVuRepository chiTietDichVuRepository,
            final ThanhToanRepository thanhtoanRepository,
            final LoaiSanPricingPort loaisanPricingPort,
            final LichDatEventPublisher lichdatEventPublisher,
            final AuditLogPort auditLogPort
    ) {
        return new LichDatLifecycleApplicationService(
                lichdatRepository,
                dichVuRepository,
                chiTietDichVuRepository,
                thanhtoanRepository,
                loaisanPricingPort,
                lichdatEventPublisher,
                auditLogPort
        );
    }

    @Bean
    LichDatKhuyenMaiCancellationApplicationService lichdatKhuyenMaiCancellationApplicationService(
            final LichDatRepository lichdatRepository,
            final KhuyenMaiRepository khuyenmaiRepository,
            final ThanhToanRepository thanhtoanRepository,
            final LoaiSanPricingPort loaisanPricingPort,
            final LichDatEventPublisher lichdatEventPublisher,
            final AuditLogPort auditLogPort
    ) {
        return new LichDatKhuyenMaiCancellationApplicationService(
                lichdatRepository,
                khuyenmaiRepository,
                thanhtoanRepository,
                loaisanPricingPort,
                lichdatEventPublisher,
                auditLogPort
        );
    }

    @Bean
    DailyRevenueReportApplicationService dailyRevenueReportApplicationService(
            final RevenueReportRepository revenueReportRepository
    ) {
        return new DailyRevenueReportApplicationService(revenueReportRepository);
    }

    @Bean
    FrontendQueryApplicationService frontendQueryApplicationService(final FrontendQueryRepository repository) {
        return new FrontendQueryApplicationService(repository);
    }

    @Bean
    AdminManagementApplicationService adminManagementApplicationService(
            final AdminManagementRepository repository,
            final PasswordHashPort passwordHashPort,
            final AuditLogPort auditLogPort
    ) {
        return new AdminManagementApplicationService(repository, passwordHashPort, auditLogPort);
    }

    @Bean
    KhachHangManagementApplicationService khachhangManagementApplicationService(
            final KhachHangManagementRepository repository
    ) {
        return new KhachHangManagementApplicationService(repository);
    }

    @Bean
    KhungGioManagementApplicationService khungGioManagementApplicationService(
            final KhungGioManagementRepository repository
    ) {
        return new KhungGioManagementApplicationService(repository);
    }

    @Bean
    @Primary
    CreateLichDatUseCase createLichDatUseCase(final LichDatApplicationService lichdatApplicationService) {
        return new TransactionalCreateLichDatUseCase(lichdatApplicationService);
    }

    @Bean
    @Primary
    CheckInLichDatUseCase checkInLichDatUseCase(final LichDatLifecycleApplicationService service) {
        return new TransactionalCheckInLichDatUseCase(service);
    }

    @Bean
    @Primary
    AddChiTietDichVuUseCase addChiTietDichVuUseCase(final LichDatLifecycleApplicationService service) {
        return new TransactionalAddChiTietDichVuUseCase(service);
    }

    @Bean
    @Primary
    CheckOutLichDatUseCase checkOutLichDatUseCase(final LichDatLifecycleApplicationService service) {
        return new TransactionalCheckOutLichDatUseCase(service);
    }

    @Bean
    @Primary
    ApplyKhuyenMaiUseCase applyKhuyenMaiUseCase(final LichDatKhuyenMaiCancellationApplicationService service) {
        return new TransactionalApplyKhuyenMaiUseCase(service);
    }

    @Bean
    @Primary
    CancelLichDatUseCase cancelLichDatUseCase(final LichDatKhuyenMaiCancellationApplicationService service) {
        return new TransactionalCancelLichDatUseCase(service);
    }

    @Bean
    @Primary
    GetDailyRevenueReportUseCase getDailyRevenueReportUseCase(final DailyRevenueReportApplicationService service) {
        return new TransactionalGetDailyRevenueReportUseCase(service);
    }

    @Bean
    @Primary
    ListLoaiSansUseCase listLoaiSansUseCase(final FrontendQueryApplicationService service) {
        return new TransactionalListLoaiSansUseCase(service);
    }

    @Bean
    @Primary
    ListDichVusUseCase listDichVusUseCase(final FrontendQueryApplicationService service) {
        return new TransactionalListDichVusUseCase(service);
    }

    @Bean
    @Primary
    ListAvailableKhuyenMaisUseCase listAvailableKhuyenMaisUseCase(final FrontendQueryApplicationService service) {
        return new TransactionalListAvailableKhuyenMaisUseCase(service);
    }

    @Bean
    @Primary
    GetLichDatDetailUseCase getLichDatDetailUseCase(final FrontendQueryApplicationService service) {
        return new TransactionalGetLichDatDetailUseCase(service);
    }

    @Bean
    @Primary
    GetScheduleUseCase getScheduleUseCase(final FrontendQueryApplicationService service) {
        return new TransactionalGetScheduleUseCase(service);
    }

    @Bean
    @Primary
    AdminManagementUseCase adminManagementUseCase(final AdminManagementApplicationService service) {
        return new TransactionalAdminManagementUseCase(service);
    }

    @Bean
    @Primary
    KhachHangManagementUseCase khachhangManagementUseCase(final KhachHangManagementApplicationService service) {
        return new TransactionalKhachHangManagementUseCase(service);
    }

    @Bean
    @Primary
    KhungGioManagementUseCase khungGioManagementUseCase(final KhungGioManagementApplicationService service) {
        return new TransactionalKhungGioManagementUseCase(service);
    }

    @Bean
    LichDatCodeGenerator lichdatCodeGenerator() {
        return new SimpleLichDatCodeGenerator();
    }

    public static class TransactionalCreateLichDatUseCase implements CreateLichDatUseCase {

        private final LichDatApplicationService delegate;

        public TransactionalCreateLichDatUseCase(final LichDatApplicationService delegate) {
            this.delegate = delegate;
        }

        @Override
        @Transactional
        public CreateLichDatResult createLichDat(final CreateLichDatCommand command) {
            return delegate.createLichDat(command);
        }
    }

    public static class TransactionalCheckInLichDatUseCase implements CheckInLichDatUseCase {

        private final CheckInLichDatUseCase delegate;

        public TransactionalCheckInLichDatUseCase(final CheckInLichDatUseCase delegate) {
            this.delegate = delegate;
        }

        @Override
        @Transactional
        public TrangThaiLichDatResult checkIn(final CheckInLichDatCommand command) {
            return delegate.checkIn(command);
        }
    }

    public static class TransactionalAddChiTietDichVuUseCase implements AddChiTietDichVuUseCase {

        private final AddChiTietDichVuUseCase delegate;

        public TransactionalAddChiTietDichVuUseCase(final AddChiTietDichVuUseCase delegate) {
            this.delegate = delegate;
        }

        @Override
        @Transactional
        public AddChiTietDichVuResult addDichVu(final AddChiTietDichVuCommand command) {
            return delegate.addDichVu(command);
        }
    }

    public static class TransactionalCheckOutLichDatUseCase implements CheckOutLichDatUseCase {

        private final CheckOutLichDatUseCase delegate;

        public TransactionalCheckOutLichDatUseCase(final CheckOutLichDatUseCase delegate) {
            this.delegate = delegate;
        }

        @Override
        @Transactional
        public CheckOutLichDatResult checkOut(final CheckOutLichDatCommand command) {
            return delegate.checkOut(command);
        }
    }

    public static class TransactionalApplyKhuyenMaiUseCase implements ApplyKhuyenMaiUseCase {

        private final ApplyKhuyenMaiUseCase delegate;

        public TransactionalApplyKhuyenMaiUseCase(final ApplyKhuyenMaiUseCase delegate) {
            this.delegate = delegate;
        }

        @Override
        @Transactional
        public ApplyKhuyenMaiResult applyKhuyenMai(final ApplyKhuyenMaiCommand command) {
            return delegate.applyKhuyenMai(command);
        }
    }

    public static class TransactionalCancelLichDatUseCase implements CancelLichDatUseCase {

        private final CancelLichDatUseCase delegate;

        public TransactionalCancelLichDatUseCase(final CancelLichDatUseCase delegate) {
            this.delegate = delegate;
        }

        @Override
        @Transactional
        public CancelLichDatResult cancelLichDat(final CancelLichDatCommand command) {
            return delegate.cancelLichDat(command);
        }
    }

    public static class TransactionalGetDailyRevenueReportUseCase implements GetDailyRevenueReportUseCase {

        private final GetDailyRevenueReportUseCase delegate;

        public TransactionalGetDailyRevenueReportUseCase(final GetDailyRevenueReportUseCase delegate) {
            this.delegate = delegate;
        }

        @Override
        @Transactional(readOnly = true)
        public DailyRevenueReportResult getDailyRevenue(final LocalDate date) {
            return delegate.getDailyRevenue(date);
        }
    }

    public static class TransactionalListLoaiSansUseCase implements ListLoaiSansUseCase {

        private final ListLoaiSansUseCase delegate;

        public TransactionalListLoaiSansUseCase(final ListLoaiSansUseCase delegate) {
            this.delegate = delegate;
        }

        @Override
        @Transactional(readOnly = true)
        public java.util.List<LoaiSanSummaryResult> listLoaiSans() {
            return delegate.listLoaiSans();
        }
    }

    public static class TransactionalListDichVusUseCase implements ListDichVusUseCase {

        private final ListDichVusUseCase delegate;

        public TransactionalListDichVusUseCase(final ListDichVusUseCase delegate) {
            this.delegate = delegate;
        }

        @Override
        @Transactional(readOnly = true)
        public java.util.List<DichVuSummaryResult> listDichVus() {
            return delegate.listDichVus();
        }
    }

    public static class TransactionalListAvailableKhuyenMaisUseCase implements ListAvailableKhuyenMaisUseCase {

        private final ListAvailableKhuyenMaisUseCase delegate;

        public TransactionalListAvailableKhuyenMaisUseCase(final ListAvailableKhuyenMaisUseCase delegate) {
            this.delegate = delegate;
        }

        @Override
        @Transactional(readOnly = true)
        public java.util.List<KhuyenMaiSummaryResult> listAvailableKhuyenMais() {
            return delegate.listAvailableKhuyenMais();
        }
    }

    public static class TransactionalGetLichDatDetailUseCase implements GetLichDatDetailUseCase {

        private final GetLichDatDetailUseCase delegate;

        public TransactionalGetLichDatDetailUseCase(final GetLichDatDetailUseCase delegate) {
            this.delegate = delegate;
        }

        @Override
        @Transactional(readOnly = true)
        public LichDatDetailResult getLichDatDetail(final java.util.UUID lichdatId) {
            return delegate.getLichDatDetail(lichdatId);
        }
    }

    public static class TransactionalGetScheduleUseCase implements GetScheduleUseCase {

        private final GetScheduleUseCase delegate;

        public TransactionalGetScheduleUseCase(final GetScheduleUseCase delegate) {
            this.delegate = delegate;
        }

        @Override
        @Transactional(readOnly = true)
        public java.util.List<ScheduleLichDatResult> getSchedule(final LocalDate date) {
            return delegate.getSchedule(date);
        }
    }

    public static class TransactionalAdminManagementUseCase implements AdminManagementUseCase {

        private final AdminManagementUseCase delegate;

        public TransactionalAdminManagementUseCase(final AdminManagementUseCase delegate) {
            this.delegate = delegate;
        }

        @Override
        @Transactional
        public AdminLoaiSanResult createLoaiSan(final UUID actorId, final String code, final BigDecimal basePricePerHour,
                                            final String locationNote, final String status) {
            return delegate.createLoaiSan(actorId, code, basePricePerHour, locationNote, status);
        }

        @Override
        @Transactional
        public AdminLoaiSanResult updateLoaiSan(final UUID actorId, final UUID loaisanId, final String code,
                                            final BigDecimal basePricePerHour, final String locationNote,
                                            final String status) {
            return delegate.updateLoaiSan(actorId, loaisanId, code, basePricePerHour, locationNote, status);
        }

        @Override
        @Transactional
        public AdminLoaiSanResult updateTrangThaiVanHanh(final UUID actorId, final UUID loaisanId, final String status) {
            return delegate.updateTrangThaiVanHanh(actorId, loaisanId, status);
        }

        @Override
        @Transactional(readOnly = true)
        public List<AdminLoaiSanResult> listLoaiSans() {
            return delegate.listLoaiSans();
        }

        @Override
        @Transactional
        public AdminDichVuResult createDichVu(final UUID actorId, final String name, final String type,
                                                        final BigDecimal price, final int stockQuantity,
                                                        final String status) {
            return delegate.createDichVu(actorId, name, type, price, stockQuantity, status);
        }

        @Override
        @Transactional
        public AdminDichVuResult updateDichVu(final UUID actorId, final UUID dichVuId,
                                                        final String name, final String type, final BigDecimal price,
                                                        final int stockQuantity, final String status) {
            return delegate.updateDichVu(actorId, dichVuId, name, type, price, stockQuantity, status);
        }

        @Override
        @Transactional
        public AdminDichVuResult adjustDichVuStock(final UUID actorId, final UUID dichVuId,
                                                             final int adjustment, final String reason) {
            return delegate.adjustDichVuStock(actorId, dichVuId, adjustment, reason);
        }

        @Override
        @Transactional
        public AdminDichVuResult updateTrangThaiDichVu(final UUID actorId, final UUID dichVuId,
                                                              final String status) {
            return delegate.updateTrangThaiDichVu(actorId, dichVuId, status);
        }

        @Override
        @Transactional(readOnly = true)
        public List<AdminDichVuResult> listDichVus() {
            return delegate.listDichVus();
        }

        @Override
        @Transactional
        public AdminKhuyenMaiResult createKhuyenMai(final UUID actorId, final String code, final String loaiGiamGia,
                                                    final BigDecimal discountValue, final int remainingQuantity,
                                                    final LocalDateTime expiredAt, final String status) {
            return delegate.createKhuyenMai(actorId, code, loaiGiamGia, discountValue, remainingQuantity, expiredAt,
                    status);
        }

        @Override
        @Transactional
        public AdminKhuyenMaiResult updateKhuyenMai(final UUID actorId, final UUID khuyenmaiId, final String code,
                                                    final String loaiGiamGia, final BigDecimal discountValue,
                                                    final int remainingQuantity, final LocalDateTime expiredAt,
                                                    final String status) {
            return delegate.updateKhuyenMai(actorId, khuyenmaiId, code, loaiGiamGia, discountValue, remainingQuantity,
                    expiredAt, status);
        }

        @Override
        @Transactional
        public AdminKhuyenMaiResult updateTrangThaiKhuyenMai(final UUID actorId, final UUID khuyenmaiId,
                                                          final String status) {
            return delegate.updateTrangThaiKhuyenMai(actorId, khuyenmaiId, status);
        }

        @Override
        @Transactional(readOnly = true)
        public List<AdminKhuyenMaiResult> listKhuyenMais() {
            return delegate.listKhuyenMais();
        }

        @Override
        @Transactional
        public AdminNhanVienResult createNhanVien(final UUID actorId, final String fullName, final String username,
                                                  final String password, final String role, final String status) {
            return delegate.createNhanVien(actorId, fullName, username, password, role, status);
        }

        @Override
        @Transactional
        public AdminNhanVienResult updateTrangThaiNhanVien(final UUID actorId, final UUID nhanvienId,
                                                        final String status) {
            return delegate.updateTrangThaiNhanVien(actorId, nhanvienId, status);
        }

        @Override
        @Transactional
        public AdminNhanVienResult updateNhanVienVaiTro(final UUID actorId, final UUID nhanvienId, final String role) {
            return delegate.updateNhanVienVaiTro(actorId, nhanvienId, role);
        }

        @Override
        @Transactional(readOnly = true)
        public List<AdminNhanVienResult> listNhanViens() {
            return delegate.listNhanViens();
        }
    }

    public static class TransactionalKhachHangManagementUseCase implements KhachHangManagementUseCase {

        private final KhachHangManagementUseCase delegate;

        public TransactionalKhachHangManagementUseCase(final KhachHangManagementUseCase delegate) {
            this.delegate = delegate;
        }

        @Override
        @Transactional(readOnly = true)
        public List<KhachHangResult> listKhachHangs(final String keyword) {
            return delegate.listKhachHangs(keyword);
        }

        @Override
        @Transactional(readOnly = true)
        public java.util.Optional<KhachHangResult> findByPhone(final String phoneNumber) {
            return delegate.findByPhone(phoneNumber);
        }

        @Override
        @Transactional
        public KhachHangResult createKhachHang(final String fullName, final String phoneNumber, final String email,
                                             final String status) {
            return delegate.createKhachHang(fullName, phoneNumber, email, status);
        }

        @Override
        @Transactional
        public KhachHangResult updateKhachHang(final UUID khachhangId, final String fullName, final String phoneNumber,
                                             final String email, final String status) {
            return delegate.updateKhachHang(khachhangId, fullName, phoneNumber, email, status);
        }

        @Override
        @Transactional
        public KhachHangResult updateKhachHangStatus(final UUID khachhangId, final String status) {
            return delegate.updateKhachHangStatus(khachhangId, status);
        }
    }

    public static class TransactionalKhungGioManagementUseCase implements KhungGioManagementUseCase {

        private final KhungGioManagementUseCase delegate;

        public TransactionalKhungGioManagementUseCase(final KhungGioManagementUseCase delegate) {
            this.delegate = delegate;
        }

        @Override
        @Transactional(readOnly = true)
        public List<KhungGioResult> listKhungGios() {
            return delegate.listKhungGios();
        }

        @Override
        @Transactional
        public KhungGioResult createKhungGio(final String name, final java.time.LocalTime startTime,
                                               final java.time.LocalTime endTime, final BigDecimal multiplier,
                                               final LocalDate effectiveFrom, final LocalDate effectiveTo,
                                               final String status) {
            return delegate.createKhungGio(name, startTime, endTime, multiplier, effectiveFrom, effectiveTo, status);
        }

        @Override
        @Transactional
        public KhungGioResult updateKhungGio(final UUID khungGioId, final String name,
                                               final java.time.LocalTime startTime,
                                               final java.time.LocalTime endTime, final BigDecimal multiplier,
                                               final LocalDate effectiveFrom, final LocalDate effectiveTo,
                                               final String status) {
            return delegate.updateKhungGio(khungGioId, name, startTime, endTime, multiplier, effectiveFrom,
                    effectiveTo, status);
        }

        @Override
        @Transactional
        public KhungGioResult updateKhungGioStatus(final UUID khungGioId, final String status) {
            return delegate.updateKhungGioStatus(khungGioId, status);
        }
    }

    private static final class SimpleLichDatCodeGenerator implements LichDatCodeGenerator {

        private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmssSSS");
        private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
        private static final int SUFFIX_LENGTH = 6;

        private final SecureRandom random = new SecureRandom();

        @Override
        public String generate() {
            return "BK-%s-%s".formatted(LocalDateTime.now().format(FORMATTER), randomSuffix());
        }

        private String randomSuffix() {
            final StringBuilder suffix = new StringBuilder(SUFFIX_LENGTH);
            for (int index = 0; index < SUFFIX_LENGTH; index++) {
                suffix.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
            }
            return suffix.toString();
        }
    }
}



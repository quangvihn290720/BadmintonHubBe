package com.badmintonhub.config;

import org.springframework.beans.factory.annotation.Value;
import com.badmintonhub.domain.shared.TimeRange;
import com.badmintonhub.domain.loaisan.LoaiSanId;
import com.badmintonhub.domain.lichdat.DepositPolicy;
import com.badmintonhub.application.lichdat.result.DepositQuoteResult;
import com.badmintonhub.application.lichdat.port.in.QuoteDepositUseCase;
import com.badmintonhub.application.admin.port.in.AdminManagementUseCase;
import com.badmintonhub.application.auth.model.TokenSubject;
import com.badmintonhub.application.auth.service.RefreshTokenService;
import com.badmintonhub.application.admin.port.out.AdminManagementRepository;
import com.badmintonhub.application.admin.port.out.PasswordHashPort;
import com.badmintonhub.application.admin.result.AdminDichVuResult;
import com.badmintonhub.application.admin.result.AdminKhuyenMaiResult;
import com.badmintonhub.application.admin.result.AdminLoaiSanResult;
import com.badmintonhub.application.admin.result.AdminNhanVienResult;
import com.badmintonhub.application.admin.service.AdminManagementApplicationService;
import com.badmintonhub.application.audit.port.out.AuditLogPort;
import com.badmintonhub.application.chitietdichvu.port.out.ChiTietDichVuRepository;
import com.badmintonhub.application.dichvu.port.out.DichVuRepository;
import com.badmintonhub.application.khachhang.port.in.KhachHangManagementUseCase;
import com.badmintonhub.application.khachhang.port.out.KhachHangManagementRepository;
import com.badmintonhub.application.khachhang.result.KhachHangResult;
import com.badmintonhub.application.khachhang.service.KhachHangManagementApplicationService;
import com.badmintonhub.application.khunggio.port.in.KhungGioManagementUseCase;
import com.badmintonhub.application.khunggio.port.out.KhungGioManagementRepository;
import com.badmintonhub.application.khunggio.result.KhungGioResult;
import com.badmintonhub.application.khunggio.service.KhungGioManagementApplicationService;
import com.badmintonhub.application.khuyenmai.port.out.KhuyenMaiRepository;
import com.badmintonhub.application.lichdat.command.*;
import com.badmintonhub.application.lichdat.port.in.*;
import com.badmintonhub.application.lichdat.port.out.*;
import com.badmintonhub.application.lichdat.result.*;
import com.badmintonhub.application.lichdat.service.LichDatApplicationService;
import com.badmintonhub.application.lichdat.service.LichDatKhuyenMaiCancellationApplicationService;
import com.badmintonhub.application.lichdat.service.LichDatLifecycleApplicationService;
import com.badmintonhub.application.lichdat.service.RescheduleLichDatApplicationService;
import com.badmintonhub.application.khachhang.port.out.KhachHangStatusPort;
import com.badmintonhub.application.khachhang.port.out.KhachHangVipRepository;
import com.badmintonhub.application.khunggio.port.out.KhungGioPricingPort;
import com.badmintonhub.application.loaisan.port.out.LoaiSanPricingPort;
import com.badmintonhub.application.lichdat.service.LichDatPricingCalculator;
import com.badmintonhub.application.notification.port.out.NotificationPort;
import com.badmintonhub.application.query.port.in.*;
import com.badmintonhub.application.query.port.out.FrontendQueryRepository;
import com.badmintonhub.application.query.result.*;
import com.badmintonhub.application.query.service.FrontendQueryApplicationService;
import com.badmintonhub.application.report.port.in.GetDailyRevenueReportUseCase;
import com.badmintonhub.application.report.port.out.RevenueReportRepository;
import com.badmintonhub.application.report.result.DailyRevenueReportResult;
import com.badmintonhub.application.report.service.DailyRevenueReportApplicationService;
import com.badmintonhub.application.thanhtoan.port.in.ListThanhToansUseCase;
import com.badmintonhub.application.thanhtoan.port.out.ThanhToanRepository;
import com.badmintonhub.application.thanhtoan.result.ThanhToanSummaryResult;
import com.badmintonhub.application.thanhtoan.service.ThanhToanQueryApplicationService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

@Configuration
class LichDatApplicationConfiguration {

    @Bean
    RescheduleLichDatApplicationService rescheduleLichDatApplicationService(final LichDatRepository lichdatRepository,
                                                                            final LoaiSanAvailabilityPort loaisanAvailabilityPort,
                                                                            final LichDatEventPublisher lichdatEventPublisher,
                                                                            final LichDatPricingCalculator lichDatPricingCalculator) {
        return new RescheduleLichDatApplicationService(lichdatRepository,
                loaisanAvailabilityPort,
                lichdatEventPublisher,
                lichDatPricingCalculator);
    }

    @Bean
    ThanhToanQueryApplicationService thanhtoanQueryApplicationService(final ThanhToanRepository thanhtoanRepository) {
        return new ThanhToanQueryApplicationService(thanhtoanRepository);
    }

    @Bean
    LichDatPricingCalculator lichDatPricingCalculator(final LoaiSanPricingPort loaisanPricingPort,
                                                      final KhungGioPricingPort khungGioPricingPort) {
        return new LichDatPricingCalculator(loaisanPricingPort, khungGioPricingPort);
    }

    @Bean
    LichDatApplicationService lichdatApplicationService(final LichDatRepository lichdatRepository,
                                                        final LoaiSanAvailabilityPort loaisanAvailabilityPort,
                                                        final LichDatCodeGenerator lichdatCodeGenerator,
                                                        final LichDatSlotLockPort lichdatSlotLockPort,
                                                        final LichDatEventPublisher lichdatEventPublisher,
                                                        final ThanhToanRepository thanhtoanRepository,
                                                        final NotificationPort notificationPort,
                                                        final KhachHangStatusPort khachhangStatusPort,
                                                        final LichDatPricingCalculator lichDatPricingCalculator,
                                                        @Value("${badmintonhub.booking.deposit-percent:30}") final int depositPercent) {
        return new LichDatApplicationService(lichdatRepository,
                loaisanAvailabilityPort,
                lichdatCodeGenerator,
                lichdatSlotLockPort,
                lichdatEventPublisher,
                thanhtoanRepository,
                notificationPort,
                khachhangStatusPort,
                lichDatPricingCalculator,
                new DepositPolicy(depositPercent));
    }

    @Bean
    QuoteDepositUseCase quoteDepositUseCase(final LichDatApplicationService lichdatApplicationService) {
        return new TransactionalQuoteDepositUseCase(lichdatApplicationService);
    }

    @Bean
    LichDatLifecycleApplicationService lichdatLifecycleApplicationService(final LichDatRepository lichdatRepository,
                                                                          final DichVuRepository dichVuRepository,
                                                                          final ChiTietDichVuRepository chiTietDichVuRepository,
                                                                          final ThanhToanRepository thanhtoanRepository,
                                                                          final LichDatPricingCalculator lichDatPricingCalculator,
                                                                          final LichDatEventPublisher lichdatEventPublisher,
                                                                          final AuditLogPort auditLogPort,
                                                                          final NotificationPort notificationPort,
                                                                          final KhachHangVipRepository khachhangVipRepository) {
        return new LichDatLifecycleApplicationService(lichdatRepository,
                dichVuRepository,
                chiTietDichVuRepository,
                thanhtoanRepository,
                lichDatPricingCalculator,
                lichdatEventPublisher,
                auditLogPort,
                notificationPort,
                khachhangVipRepository);
    }

    @Bean
    LichDatKhuyenMaiCancellationApplicationService lichdatKhuyenMaiCancellationApplicationService(final LichDatRepository lichdatRepository,
                                                                                                  final KhuyenMaiRepository khuyenmaiRepository,
                                                                                                  final ThanhToanRepository thanhtoanRepository,
                                                                                                  final LoaiSanPricingPort loaisanPricingPort,
                                                                                                  final LichDatEventPublisher lichdatEventPublisher,
                                                                                                  final AuditLogPort auditLogPort,
                                                                                                  final NotificationPort notificationPort) {
        return new LichDatKhuyenMaiCancellationApplicationService(lichdatRepository,
                khuyenmaiRepository,
                thanhtoanRepository,
                loaisanPricingPort,
                lichdatEventPublisher,
                auditLogPort,
                notificationPort);
    }

    @Bean
    DailyRevenueReportApplicationService dailyRevenueReportApplicationService(final RevenueReportRepository revenueReportRepository) {
        return new DailyRevenueReportApplicationService(revenueReportRepository);
    }

    @Bean
    FrontendQueryApplicationService frontendQueryApplicationService(final FrontendQueryRepository repository) {
        return new FrontendQueryApplicationService(repository);
    }

    @Bean
    AdminManagementApplicationService adminManagementApplicationService(final AdminManagementRepository repository,
                                                                        final PasswordHashPort passwordHashPort,
                                                                        final AuditLogPort auditLogPort,
                                                                        final RefreshTokenService refreshTokenService) {
        return new AdminManagementApplicationService(repository, passwordHashPort, auditLogPort,
                nhanvienId -> refreshTokenService.revokeAllSessions(TokenSubject.SubjectType.STAFF, nhanvienId));
    }

    @Bean
    KhachHangManagementApplicationService khachhangManagementApplicationService(final KhachHangManagementRepository repository) {
        return new KhachHangManagementApplicationService(repository);
    }

    @Bean
    KhungGioManagementApplicationService khungGioManagementApplicationService(final KhungGioManagementRepository repository) {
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
    RescheduleLichDatUseCase rescheduleLichDatUseCase(final RescheduleLichDatApplicationService service) {
        return new TransactionalRescheduleLichDatUseCase(service);
    }

    @Bean
    @Primary
    ListThanhToansUseCase listThanhToansUseCase(final ThanhToanQueryApplicationService service) {
        return new TransactionalListThanhToansUseCase(service);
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
    GetCustomerLichDatsUseCase getCustomerLichDatsUseCase(final FrontendQueryApplicationService service) {
        return new TransactionalGetCustomerLichDatsUseCase(service);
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

    public static class TransactionalQuoteDepositUseCase implements QuoteDepositUseCase {

        private final QuoteDepositUseCase delegate;

        public TransactionalQuoteDepositUseCase(final QuoteDepositUseCase delegate) {
            this.delegate = delegate;
        }

        @Override
        @Transactional(readOnly = true)
        public DepositQuoteResult quoteDeposit(final LoaiSanId loaisanId, final TimeRange timeRange) {
            return delegate.quoteDeposit(loaisanId, timeRange);
        }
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

    public static class TransactionalRescheduleLichDatUseCase implements RescheduleLichDatUseCase {

        private final RescheduleLichDatUseCase delegate;

        public TransactionalRescheduleLichDatUseCase(final RescheduleLichDatUseCase delegate) {
            this.delegate = delegate;
        }

        @Override
        @Transactional
        public RescheduleLichDatResult reschedule(final RescheduleLichDatCommand command) {
            return delegate.reschedule(command);
        }
    }

    public static class TransactionalListThanhToansUseCase implements ListThanhToansUseCase {

        private final ListThanhToansUseCase delegate;

        public TransactionalListThanhToansUseCase(final ListThanhToansUseCase delegate) {
            this.delegate = delegate;
        }

        @Override
        @Transactional(readOnly = true)
        public List<ThanhToanSummaryResult> listByDate(final LocalDate date) {
            return delegate.listByDate(date);
        }

        @Override
        @Transactional(readOnly = true)
        public List<ThanhToanSummaryResult> listByLichDatId(final UUID lichdatId) {
            return delegate.listByLichDatId(lichdatId);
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

    public static class TransactionalGetCustomerLichDatsUseCase implements GetCustomerLichDatsUseCase {

        private final GetCustomerLichDatsUseCase delegate;

        public TransactionalGetCustomerLichDatsUseCase(final GetCustomerLichDatsUseCase delegate) {
            this.delegate = delegate;
        }

        @Override
        @Transactional(readOnly = true)
        public java.util.List<ScheduleLichDatResult> getLichDatsByKhachHang(final java.util.UUID khachhangId) {
            return delegate.getLichDatsByKhachHang(khachhangId);
        }
    }

    public static class TransactionalAdminManagementUseCase implements AdminManagementUseCase {

        private final AdminManagementUseCase delegate;

        public TransactionalAdminManagementUseCase(final AdminManagementUseCase delegate) {
            this.delegate = delegate;
        }

        @Override
        @Transactional
        public AdminLoaiSanResult createLoaiSan(final UUID actorId,
                                                final String code,
                                                final BigDecimal basePricePerHour,
                                                final String locationNote,
                                                final String status) {
            return delegate.createLoaiSan(actorId, code, basePricePerHour, locationNote, status);
        }

        @Override
        @Transactional
        public AdminLoaiSanResult updateLoaiSan(final UUID actorId,
                                                final UUID loaisanId,
                                                final String code,
                                                final BigDecimal basePricePerHour,
                                                final String locationNote,
                                                final String status) {
            return delegate.updateLoaiSan(actorId, loaisanId, code, basePricePerHour, locationNote, status);
        }

        @Override
        @Transactional
        public AdminLoaiSanResult updateTrangThaiVanHanh(final UUID actorId,
                                                         final UUID loaisanId,
                                                         final String status) {
            return delegate.updateTrangThaiVanHanh(actorId, loaisanId, status);
        }

        @Override
        @Transactional(readOnly = true)
        public List<AdminLoaiSanResult> listLoaiSans() {
            return delegate.listLoaiSans();
        }

        @Override
        @Transactional
        public AdminDichVuResult createDichVu(final UUID actorId,
                                              final String name,
                                              final String type,
                                              final BigDecimal price,
                                              final int stockQuantity,
                                              final String status) {
            return delegate.createDichVu(actorId, name, type, price, stockQuantity, status);
        }

        @Override
        @Transactional
        public AdminDichVuResult updateDichVu(final UUID actorId,
                                              final UUID dichVuId,
                                              final String name,
                                              final String type,
                                              final BigDecimal price,
                                              final int stockQuantity,
                                              final String status) {
            return delegate.updateDichVu(actorId, dichVuId, name, type, price, stockQuantity, status);
        }

        @Override
        @Transactional
        public AdminDichVuResult adjustDichVuStock(final UUID actorId,
                                                   final UUID dichVuId,
                                                   final int adjustment,
                                                   final String reason) {
            return delegate.adjustDichVuStock(actorId, dichVuId, adjustment, reason);
        }

        @Override
        @Transactional
        public AdminDichVuResult updateTrangThaiDichVu(final UUID actorId, final UUID dichVuId, final String status) {
            return delegate.updateTrangThaiDichVu(actorId, dichVuId, status);
        }

        @Override
        @Transactional(readOnly = true)
        public List<AdminDichVuResult> listDichVus() {
            return delegate.listDichVus();
        }

        @Override
        @Transactional
        public AdminKhuyenMaiResult createKhuyenMai(final UUID actorId,
                                                    final String code,
                                                    final String loaiGiamGia,
                                                    final BigDecimal discountValue,
                                                    final int remainingQuantity,
                                                    final LocalDateTime expiredAt,
                                                    final String status) {
            return delegate.createKhuyenMai(actorId,
                    code,
                    loaiGiamGia,
                    discountValue,
                    remainingQuantity,
                    expiredAt,
                    status);
        }

        @Override
        @Transactional
        public AdminKhuyenMaiResult updateKhuyenMai(final UUID actorId,
                                                    final UUID khuyenmaiId,
                                                    final String code,
                                                    final String loaiGiamGia,
                                                    final BigDecimal discountValue,
                                                    final int remainingQuantity,
                                                    final LocalDateTime expiredAt,
                                                    final String status) {
            return delegate.updateKhuyenMai(actorId,
                    khuyenmaiId,
                    code,
                    loaiGiamGia,
                    discountValue,
                    remainingQuantity,
                    expiredAt,
                    status);
        }

        @Override
        @Transactional
        public AdminKhuyenMaiResult updateTrangThaiKhuyenMai(final UUID actorId,
                                                             final UUID khuyenmaiId,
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
        public AdminNhanVienResult createNhanVien(final UUID actorId,
                                                  final String fullName,
                                                  final String username,
                                                  final String password,
                                                  final String role,
                                                  final String status) {
            return delegate.createNhanVien(actorId, fullName, username, password, role, status);
        }

        @Override
        @Transactional
        public AdminNhanVienResult updateTrangThaiNhanVien(final UUID actorId,
                                                           final UUID nhanvienId,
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
        public KhachHangResult createKhachHang(final String fullName,
                                               final String phoneNumber,
                                               final String email,
                                               final String status) {
            return delegate.createKhachHang(fullName, phoneNumber, email, status);
        }

        @Override
        @Transactional
        public KhachHangResult updateKhachHang(final UUID khachhangId,
                                               final String fullName,
                                               final String phoneNumber,
                                               final String email,
                                               final String status) {
            return delegate.updateKhachHang(khachhangId, fullName, phoneNumber, email, status);
        }

        @Override
        @Transactional
        public KhachHangResult updateKhachHangStatus(final UUID khachhangId, final String status) {
            return delegate.updateKhachHangStatus(khachhangId, status);
        }

        @Override
        @Transactional
        public KhachHangResult blacklistKhachHang(final UUID khachhangId, final String reason) {
            return delegate.blacklistKhachHang(khachhangId, reason);
        }

        @Override
        @Transactional
        public KhachHangResult activateKhachHang(final UUID khachhangId) {
            return delegate.activateKhachHang(khachhangId);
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
        public KhungGioResult createKhungGio(final String name,
                                             final java.time.LocalTime startTime,
                                             final java.time.LocalTime endTime,
                                             final BigDecimal multiplier,
                                             final LocalDate effectiveFrom,
                                             final LocalDate effectiveTo,
                                             final String status) {
            return delegate.createKhungGio(name, startTime, endTime, multiplier, effectiveFrom, effectiveTo, status);
        }

        @Override
        @Transactional
        public KhungGioResult updateKhungGio(final UUID khungGioId,
                                             final String name,
                                             final java.time.LocalTime startTime,
                                             final java.time.LocalTime endTime,
                                             final BigDecimal multiplier,
                                             final LocalDate effectiveFrom,
                                             final LocalDate effectiveTo,
                                             final String status) {
            return delegate.updateKhungGio(khungGioId,
                    name,
                    startTime,
                    endTime,
                    multiplier,
                    effectiveFrom,
                    effectiveTo,
                    status);
        }

        @Override
        @Transactional
        public KhungGioResult updateKhungGioStatus(final UUID khungGioId, final String status) {
            return delegate.updateKhungGioStatus(khungGioId, status);
        }
    }

    private static final class SimpleLichDatCodeGenerator implements LichDatCodeGenerator {

        private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.BASIC_ISO_DATE;
        private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HHmmss");
        private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
        private static final int SUFFIX_LENGTH = 4;
        private static final int MAX_CODE_LENGTH = 30;

        private final SecureRandom random = new SecureRandom();

        @Override
        public String generate() {
            final LocalDateTime now = LocalDateTime.now();
            final String code = "BK-%s-%s-%s".formatted(
                    now.format(DATE_FORMATTER),
                    now.format(TIME_FORMATTER),
                    randomSuffix());
            if (code.length() > MAX_CODE_LENGTH) {
                throw new IllegalStateException("Generated lichdat code exceeds column limit: " + code);
            }
            return code;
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



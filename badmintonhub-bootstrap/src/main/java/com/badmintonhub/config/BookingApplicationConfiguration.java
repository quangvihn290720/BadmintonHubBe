package com.badmintonhub.config;

import com.badmintonhub.application.booking.command.CreateBookingCommand;
import com.badmintonhub.application.booking.command.AddBookingServiceItemCommand;
import com.badmintonhub.application.booking.command.ApplyPromotionCommand;
import com.badmintonhub.application.booking.command.CancelBookingCommand;
import com.badmintonhub.application.booking.command.CheckInBookingCommand;
import com.badmintonhub.application.booking.command.CheckOutBookingCommand;
import com.badmintonhub.application.admin.port.in.AdminManagementUseCase;
import com.badmintonhub.application.admin.port.out.AdminManagementRepository;
import com.badmintonhub.application.admin.port.out.PasswordHashPort;
import com.badmintonhub.application.admin.result.AdminCourtResult;
import com.badmintonhub.application.admin.result.AdminEmployeeResult;
import com.badmintonhub.application.admin.result.AdminPromotionResult;
import com.badmintonhub.application.admin.result.AdminServiceItemResult;
import com.badmintonhub.application.admin.service.AdminManagementApplicationService;
import com.badmintonhub.application.audit.port.out.AuditLogPort;
import com.badmintonhub.application.booking.port.in.AddBookingServiceItemUseCase;
import com.badmintonhub.application.booking.port.in.ApplyPromotionUseCase;
import com.badmintonhub.application.booking.port.in.CancelBookingUseCase;
import com.badmintonhub.application.booking.port.in.CheckInBookingUseCase;
import com.badmintonhub.application.booking.port.in.CheckOutBookingUseCase;
import com.badmintonhub.application.booking.port.in.CreateBookingUseCase;
import com.badmintonhub.application.booking.port.out.BookingCodeGenerator;
import com.badmintonhub.application.booking.port.out.BookingEventPublisher;
import com.badmintonhub.application.booking.port.out.BookingRepository;
import com.badmintonhub.application.booking.port.out.BookingSlotLockPort;
import com.badmintonhub.application.booking.port.out.CourtAvailabilityPort;
import com.badmintonhub.application.booking.result.AddBookingServiceItemResult;
import com.badmintonhub.application.booking.result.ApplyPromotionResult;
import com.badmintonhub.application.booking.result.BookingStatusResult;
import com.badmintonhub.application.booking.result.CancelBookingResult;
import com.badmintonhub.application.booking.result.CheckOutBookingResult;
import com.badmintonhub.application.booking.result.CreateBookingResult;
import com.badmintonhub.application.booking.service.BookingPromotionCancellationApplicationService;
import com.badmintonhub.application.booking.service.BookingLifecycleApplicationService;
import com.badmintonhub.application.booking.service.BookingApplicationService;
import com.badmintonhub.application.bookingserviceitem.port.out.BookingServiceItemRepository;
import com.badmintonhub.application.court.port.out.CourtPricingPort;
import com.badmintonhub.application.customer.port.in.CustomerManagementUseCase;
import com.badmintonhub.application.customer.port.out.CustomerManagementRepository;
import com.badmintonhub.application.customer.result.CustomerResult;
import com.badmintonhub.application.customer.service.CustomerManagementApplicationService;
import com.badmintonhub.application.payment.port.out.PaymentRepository;
import com.badmintonhub.application.pricing.port.in.PriceRuleManagementUseCase;
import com.badmintonhub.application.pricing.port.out.PriceRuleManagementRepository;
import com.badmintonhub.application.pricing.result.PriceRuleResult;
import com.badmintonhub.application.pricing.service.PriceRuleManagementApplicationService;
import com.badmintonhub.application.promotion.port.out.PromotionRepository;
import com.badmintonhub.application.query.port.in.GetBookingDetailUseCase;
import com.badmintonhub.application.query.port.in.GetScheduleUseCase;
import com.badmintonhub.application.query.port.in.ListAvailablePromotionsUseCase;
import com.badmintonhub.application.query.port.in.ListCourtsUseCase;
import com.badmintonhub.application.query.port.in.ListServiceItemsUseCase;
import com.badmintonhub.application.query.port.out.FrontendQueryRepository;
import com.badmintonhub.application.query.result.BookingDetailResult;
import com.badmintonhub.application.query.result.CourtSummaryResult;
import com.badmintonhub.application.query.result.PromotionSummaryResult;
import com.badmintonhub.application.query.result.ScheduleBookingResult;
import com.badmintonhub.application.query.result.ServiceItemSummaryResult;
import com.badmintonhub.application.query.service.FrontendQueryApplicationService;
import com.badmintonhub.application.report.port.in.GetDailyRevenueReportUseCase;
import com.badmintonhub.application.report.port.out.RevenueReportRepository;
import com.badmintonhub.application.report.result.DailyRevenueReportResult;
import com.badmintonhub.application.report.service.DailyRevenueReportApplicationService;
import com.badmintonhub.application.serviceitem.port.out.ServiceItemRepository;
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
class BookingApplicationConfiguration {

    @Bean
    BookingApplicationService bookingApplicationService(
            final BookingRepository bookingRepository,
            final CourtAvailabilityPort courtAvailabilityPort,
            final BookingCodeGenerator bookingCodeGenerator,
            final BookingSlotLockPort bookingSlotLockPort,
            final BookingEventPublisher bookingEventPublisher,
            final PaymentRepository paymentRepository
    ) {
        return new BookingApplicationService(
                bookingRepository,
                courtAvailabilityPort,
                bookingCodeGenerator,
                bookingSlotLockPort,
                bookingEventPublisher,
                paymentRepository
        );
    }

    @Bean
    BookingLifecycleApplicationService bookingLifecycleApplicationService(
            final BookingRepository bookingRepository,
            final ServiceItemRepository serviceItemRepository,
            final BookingServiceItemRepository bookingServiceItemRepository,
            final PaymentRepository paymentRepository,
            final CourtPricingPort courtPricingPort,
            final BookingEventPublisher bookingEventPublisher,
            final AuditLogPort auditLogPort
    ) {
        return new BookingLifecycleApplicationService(
                bookingRepository,
                serviceItemRepository,
                bookingServiceItemRepository,
                paymentRepository,
                courtPricingPort,
                bookingEventPublisher,
                auditLogPort
        );
    }

    @Bean
    BookingPromotionCancellationApplicationService bookingPromotionCancellationApplicationService(
            final BookingRepository bookingRepository,
            final PromotionRepository promotionRepository,
            final PaymentRepository paymentRepository,
            final CourtPricingPort courtPricingPort,
            final BookingEventPublisher bookingEventPublisher,
            final AuditLogPort auditLogPort
    ) {
        return new BookingPromotionCancellationApplicationService(
                bookingRepository,
                promotionRepository,
                paymentRepository,
                courtPricingPort,
                bookingEventPublisher,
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
    CustomerManagementApplicationService customerManagementApplicationService(
            final CustomerManagementRepository repository
    ) {
        return new CustomerManagementApplicationService(repository);
    }

    @Bean
    PriceRuleManagementApplicationService priceRuleManagementApplicationService(
            final PriceRuleManagementRepository repository
    ) {
        return new PriceRuleManagementApplicationService(repository);
    }

    @Bean
    @Primary
    CreateBookingUseCase createBookingUseCase(final BookingApplicationService bookingApplicationService) {
        return new TransactionalCreateBookingUseCase(bookingApplicationService);
    }

    @Bean
    @Primary
    CheckInBookingUseCase checkInBookingUseCase(final BookingLifecycleApplicationService service) {
        return new TransactionalCheckInBookingUseCase(service);
    }

    @Bean
    @Primary
    AddBookingServiceItemUseCase addBookingServiceItemUseCase(final BookingLifecycleApplicationService service) {
        return new TransactionalAddBookingServiceItemUseCase(service);
    }

    @Bean
    @Primary
    CheckOutBookingUseCase checkOutBookingUseCase(final BookingLifecycleApplicationService service) {
        return new TransactionalCheckOutBookingUseCase(service);
    }

    @Bean
    @Primary
    ApplyPromotionUseCase applyPromotionUseCase(final BookingPromotionCancellationApplicationService service) {
        return new TransactionalApplyPromotionUseCase(service);
    }

    @Bean
    @Primary
    CancelBookingUseCase cancelBookingUseCase(final BookingPromotionCancellationApplicationService service) {
        return new TransactionalCancelBookingUseCase(service);
    }

    @Bean
    @Primary
    GetDailyRevenueReportUseCase getDailyRevenueReportUseCase(final DailyRevenueReportApplicationService service) {
        return new TransactionalGetDailyRevenueReportUseCase(service);
    }

    @Bean
    @Primary
    ListCourtsUseCase listCourtsUseCase(final FrontendQueryApplicationService service) {
        return new TransactionalListCourtsUseCase(service);
    }

    @Bean
    @Primary
    ListServiceItemsUseCase listServiceItemsUseCase(final FrontendQueryApplicationService service) {
        return new TransactionalListServiceItemsUseCase(service);
    }

    @Bean
    @Primary
    ListAvailablePromotionsUseCase listAvailablePromotionsUseCase(final FrontendQueryApplicationService service) {
        return new TransactionalListAvailablePromotionsUseCase(service);
    }

    @Bean
    @Primary
    GetBookingDetailUseCase getBookingDetailUseCase(final FrontendQueryApplicationService service) {
        return new TransactionalGetBookingDetailUseCase(service);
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
    CustomerManagementUseCase customerManagementUseCase(final CustomerManagementApplicationService service) {
        return new TransactionalCustomerManagementUseCase(service);
    }

    @Bean
    @Primary
    PriceRuleManagementUseCase priceRuleManagementUseCase(final PriceRuleManagementApplicationService service) {
        return new TransactionalPriceRuleManagementUseCase(service);
    }

    @Bean
    BookingCodeGenerator bookingCodeGenerator() {
        return new SimpleBookingCodeGenerator();
    }

    public static class TransactionalCreateBookingUseCase implements CreateBookingUseCase {

        private final BookingApplicationService delegate;

        public TransactionalCreateBookingUseCase(final BookingApplicationService delegate) {
            this.delegate = delegate;
        }

        @Override
        @Transactional
        public CreateBookingResult createBooking(final CreateBookingCommand command) {
            return delegate.createBooking(command);
        }
    }

    public static class TransactionalCheckInBookingUseCase implements CheckInBookingUseCase {

        private final CheckInBookingUseCase delegate;

        public TransactionalCheckInBookingUseCase(final CheckInBookingUseCase delegate) {
            this.delegate = delegate;
        }

        @Override
        @Transactional
        public BookingStatusResult checkIn(final CheckInBookingCommand command) {
            return delegate.checkIn(command);
        }
    }

    public static class TransactionalAddBookingServiceItemUseCase implements AddBookingServiceItemUseCase {

        private final AddBookingServiceItemUseCase delegate;

        public TransactionalAddBookingServiceItemUseCase(final AddBookingServiceItemUseCase delegate) {
            this.delegate = delegate;
        }

        @Override
        @Transactional
        public AddBookingServiceItemResult addServiceItem(final AddBookingServiceItemCommand command) {
            return delegate.addServiceItem(command);
        }
    }

    public static class TransactionalCheckOutBookingUseCase implements CheckOutBookingUseCase {

        private final CheckOutBookingUseCase delegate;

        public TransactionalCheckOutBookingUseCase(final CheckOutBookingUseCase delegate) {
            this.delegate = delegate;
        }

        @Override
        @Transactional
        public CheckOutBookingResult checkOut(final CheckOutBookingCommand command) {
            return delegate.checkOut(command);
        }
    }

    public static class TransactionalApplyPromotionUseCase implements ApplyPromotionUseCase {

        private final ApplyPromotionUseCase delegate;

        public TransactionalApplyPromotionUseCase(final ApplyPromotionUseCase delegate) {
            this.delegate = delegate;
        }

        @Override
        @Transactional
        public ApplyPromotionResult applyPromotion(final ApplyPromotionCommand command) {
            return delegate.applyPromotion(command);
        }
    }

    public static class TransactionalCancelBookingUseCase implements CancelBookingUseCase {

        private final CancelBookingUseCase delegate;

        public TransactionalCancelBookingUseCase(final CancelBookingUseCase delegate) {
            this.delegate = delegate;
        }

        @Override
        @Transactional
        public CancelBookingResult cancelBooking(final CancelBookingCommand command) {
            return delegate.cancelBooking(command);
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

    public static class TransactionalListCourtsUseCase implements ListCourtsUseCase {

        private final ListCourtsUseCase delegate;

        public TransactionalListCourtsUseCase(final ListCourtsUseCase delegate) {
            this.delegate = delegate;
        }

        @Override
        @Transactional(readOnly = true)
        public java.util.List<CourtSummaryResult> listCourts() {
            return delegate.listCourts();
        }
    }

    public static class TransactionalListServiceItemsUseCase implements ListServiceItemsUseCase {

        private final ListServiceItemsUseCase delegate;

        public TransactionalListServiceItemsUseCase(final ListServiceItemsUseCase delegate) {
            this.delegate = delegate;
        }

        @Override
        @Transactional(readOnly = true)
        public java.util.List<ServiceItemSummaryResult> listServiceItems() {
            return delegate.listServiceItems();
        }
    }

    public static class TransactionalListAvailablePromotionsUseCase implements ListAvailablePromotionsUseCase {

        private final ListAvailablePromotionsUseCase delegate;

        public TransactionalListAvailablePromotionsUseCase(final ListAvailablePromotionsUseCase delegate) {
            this.delegate = delegate;
        }

        @Override
        @Transactional(readOnly = true)
        public java.util.List<PromotionSummaryResult> listAvailablePromotions() {
            return delegate.listAvailablePromotions();
        }
    }

    public static class TransactionalGetBookingDetailUseCase implements GetBookingDetailUseCase {

        private final GetBookingDetailUseCase delegate;

        public TransactionalGetBookingDetailUseCase(final GetBookingDetailUseCase delegate) {
            this.delegate = delegate;
        }

        @Override
        @Transactional(readOnly = true)
        public BookingDetailResult getBookingDetail(final java.util.UUID bookingId) {
            return delegate.getBookingDetail(bookingId);
        }
    }

    public static class TransactionalGetScheduleUseCase implements GetScheduleUseCase {

        private final GetScheduleUseCase delegate;

        public TransactionalGetScheduleUseCase(final GetScheduleUseCase delegate) {
            this.delegate = delegate;
        }

        @Override
        @Transactional(readOnly = true)
        public java.util.List<ScheduleBookingResult> getSchedule(final LocalDate date) {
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
        public AdminCourtResult createCourt(final UUID actorId, final String code, final BigDecimal basePricePerHour,
                                            final String locationNote, final String status) {
            return delegate.createCourt(actorId, code, basePricePerHour, locationNote, status);
        }

        @Override
        @Transactional
        public AdminCourtResult updateCourt(final UUID actorId, final UUID courtId, final String code,
                                            final BigDecimal basePricePerHour, final String locationNote,
                                            final String status) {
            return delegate.updateCourt(actorId, courtId, code, basePricePerHour, locationNote, status);
        }

        @Override
        @Transactional
        public AdminCourtResult updateCourtStatus(final UUID actorId, final UUID courtId, final String status) {
            return delegate.updateCourtStatus(actorId, courtId, status);
        }

        @Override
        @Transactional(readOnly = true)
        public List<AdminCourtResult> listCourts() {
            return delegate.listCourts();
        }

        @Override
        @Transactional
        public AdminServiceItemResult createServiceItem(final UUID actorId, final String name, final String type,
                                                        final BigDecimal price, final int stockQuantity,
                                                        final String status) {
            return delegate.createServiceItem(actorId, name, type, price, stockQuantity, status);
        }

        @Override
        @Transactional
        public AdminServiceItemResult updateServiceItem(final UUID actorId, final UUID serviceItemId,
                                                        final String name, final String type, final BigDecimal price,
                                                        final int stockQuantity, final String status) {
            return delegate.updateServiceItem(actorId, serviceItemId, name, type, price, stockQuantity, status);
        }

        @Override
        @Transactional
        public AdminServiceItemResult adjustServiceItemStock(final UUID actorId, final UUID serviceItemId,
                                                             final int adjustment, final String reason) {
            return delegate.adjustServiceItemStock(actorId, serviceItemId, adjustment, reason);
        }

        @Override
        @Transactional
        public AdminServiceItemResult updateServiceItemStatus(final UUID actorId, final UUID serviceItemId,
                                                              final String status) {
            return delegate.updateServiceItemStatus(actorId, serviceItemId, status);
        }

        @Override
        @Transactional(readOnly = true)
        public List<AdminServiceItemResult> listServiceItems() {
            return delegate.listServiceItems();
        }

        @Override
        @Transactional
        public AdminPromotionResult createPromotion(final UUID actorId, final String code, final String discountType,
                                                    final BigDecimal discountValue, final int remainingQuantity,
                                                    final LocalDateTime expiredAt, final String status) {
            return delegate.createPromotion(actorId, code, discountType, discountValue, remainingQuantity, expiredAt,
                    status);
        }

        @Override
        @Transactional
        public AdminPromotionResult updatePromotion(final UUID actorId, final UUID promotionId, final String code,
                                                    final String discountType, final BigDecimal discountValue,
                                                    final int remainingQuantity, final LocalDateTime expiredAt,
                                                    final String status) {
            return delegate.updatePromotion(actorId, promotionId, code, discountType, discountValue, remainingQuantity,
                    expiredAt, status);
        }

        @Override
        @Transactional
        public AdminPromotionResult updatePromotionStatus(final UUID actorId, final UUID promotionId,
                                                          final String status) {
            return delegate.updatePromotionStatus(actorId, promotionId, status);
        }

        @Override
        @Transactional(readOnly = true)
        public List<AdminPromotionResult> listPromotions() {
            return delegate.listPromotions();
        }

        @Override
        @Transactional
        public AdminEmployeeResult createEmployee(final UUID actorId, final String fullName, final String username,
                                                  final String password, final String role, final String status) {
            return delegate.createEmployee(actorId, fullName, username, password, role, status);
        }

        @Override
        @Transactional
        public AdminEmployeeResult updateEmployeeStatus(final UUID actorId, final UUID employeeId,
                                                        final String status) {
            return delegate.updateEmployeeStatus(actorId, employeeId, status);
        }

        @Override
        @Transactional
        public AdminEmployeeResult updateEmployeeRole(final UUID actorId, final UUID employeeId, final String role) {
            return delegate.updateEmployeeRole(actorId, employeeId, role);
        }

        @Override
        @Transactional(readOnly = true)
        public List<AdminEmployeeResult> listEmployees() {
            return delegate.listEmployees();
        }
    }

    public static class TransactionalCustomerManagementUseCase implements CustomerManagementUseCase {

        private final CustomerManagementUseCase delegate;

        public TransactionalCustomerManagementUseCase(final CustomerManagementUseCase delegate) {
            this.delegate = delegate;
        }

        @Override
        @Transactional(readOnly = true)
        public List<CustomerResult> listCustomers(final String keyword) {
            return delegate.listCustomers(keyword);
        }

        @Override
        @Transactional(readOnly = true)
        public java.util.Optional<CustomerResult> findByPhone(final String phoneNumber) {
            return delegate.findByPhone(phoneNumber);
        }

        @Override
        @Transactional
        public CustomerResult createCustomer(final String fullName, final String phoneNumber, final String email,
                                             final String status) {
            return delegate.createCustomer(fullName, phoneNumber, email, status);
        }

        @Override
        @Transactional
        public CustomerResult updateCustomer(final UUID customerId, final String fullName, final String phoneNumber,
                                             final String email, final String status) {
            return delegate.updateCustomer(customerId, fullName, phoneNumber, email, status);
        }

        @Override
        @Transactional
        public CustomerResult updateCustomerStatus(final UUID customerId, final String status) {
            return delegate.updateCustomerStatus(customerId, status);
        }
    }

    public static class TransactionalPriceRuleManagementUseCase implements PriceRuleManagementUseCase {

        private final PriceRuleManagementUseCase delegate;

        public TransactionalPriceRuleManagementUseCase(final PriceRuleManagementUseCase delegate) {
            this.delegate = delegate;
        }

        @Override
        @Transactional(readOnly = true)
        public List<PriceRuleResult> listPriceRules() {
            return delegate.listPriceRules();
        }

        @Override
        @Transactional
        public PriceRuleResult createPriceRule(final String name, final java.time.LocalTime startTime,
                                               final java.time.LocalTime endTime, final BigDecimal multiplier,
                                               final LocalDate effectiveFrom, final LocalDate effectiveTo,
                                               final String status) {
            return delegate.createPriceRule(name, startTime, endTime, multiplier, effectiveFrom, effectiveTo, status);
        }

        @Override
        @Transactional
        public PriceRuleResult updatePriceRule(final UUID priceRuleId, final String name,
                                               final java.time.LocalTime startTime,
                                               final java.time.LocalTime endTime, final BigDecimal multiplier,
                                               final LocalDate effectiveFrom, final LocalDate effectiveTo,
                                               final String status) {
            return delegate.updatePriceRule(priceRuleId, name, startTime, endTime, multiplier, effectiveFrom,
                    effectiveTo, status);
        }

        @Override
        @Transactional
        public PriceRuleResult updatePriceRuleStatus(final UUID priceRuleId, final String status) {
            return delegate.updatePriceRuleStatus(priceRuleId, status);
        }
    }

    private static final class SimpleBookingCodeGenerator implements BookingCodeGenerator {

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

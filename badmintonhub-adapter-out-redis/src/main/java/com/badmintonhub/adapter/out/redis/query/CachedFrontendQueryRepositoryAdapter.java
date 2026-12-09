package com.badmintonhub.adapter.out.redis.query;

import com.badmintonhub.application.query.port.out.FrontendQueryRepository;
import com.badmintonhub.application.query.result.DichVuSummaryResult;
import com.badmintonhub.application.query.result.KhuyenMaiSummaryResult;
import com.badmintonhub.application.query.result.LichDatDetailResult;
import com.badmintonhub.application.query.result.LoaiSanSummaryResult;
import com.badmintonhub.application.query.result.ScheduleLichDatResult;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@Primary
@ConditionalOnProperty(prefix = "badmintonhub.redis", name = "enabled", havingValue = "true", matchIfMissing = true)
class CachedFrontendQueryRepositoryAdapter implements FrontendQueryRepository {

    private static final Duration LOAI_SAN_CACHE_TTL = Duration.ofMinutes(5);
    private static final String LOAI_SAN_CACHE_KEY = "query:loaisans";

    private final FrontendQueryRepository delegate;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper();

    CachedFrontendQueryRepositoryAdapter(@Qualifier("frontendQueryRepositoryAdapter") final FrontendQueryRepository delegate,
                                         final StringRedisTemplate redisTemplate) {
        this.delegate = delegate;
        this.redisTemplate = redisTemplate;
    }

    @Override
    public List<LoaiSanSummaryResult> listLoaiSans() {
        final String cached = redisTemplate.opsForValue().get(LOAI_SAN_CACHE_KEY);
        if (cached != null) {
            try {
                return objectMapper.readValue(cached, new TypeReference<>() {
                });
            } catch (Exception ignored) {
                // Fall through to reload cache.
            }
        }
        final List<LoaiSanSummaryResult> results = delegate.listLoaiSans();
        try {
            redisTemplate.opsForValue()
                    .set(LOAI_SAN_CACHE_KEY, objectMapper.writeValueAsString(results), LOAI_SAN_CACHE_TTL);
        } catch (Exception ignored) {
            // Cache is best-effort.
        }
        return results;
    }

    @Override
    public List<DichVuSummaryResult> listDichVus() {
        return delegate.listDichVus();
    }

    @Override
    public List<KhuyenMaiSummaryResult> listAvailableKhuyenMais() {
        return delegate.listAvailableKhuyenMais();
    }

    @Override
    public Optional<LichDatDetailResult> findLichDatDetail(final UUID lichdatId) {
        return delegate.findLichDatDetail(lichdatId);
    }

    @Override
    public List<ScheduleLichDatResult> schedule(final LocalDate date) {
        return delegate.schedule(date);
    }

    @Override
    public List<ScheduleLichDatResult> listLichDatsByKhachHang(final UUID khachhangId) {
        return delegate.listLichDatsByKhachHang(khachhangId);
    }
}

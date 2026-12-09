package com.badmintonhub.application.auth.port.out;

import com.badmintonhub.application.auth.model.TokenSubject;

import java.util.Optional;
import java.util.UUID;

/**
 * Nạp lại chủ thể hiện tại (chỉ khi còn ACTIVE) khi refresh, để token mới phản ánh vai trò/trạng thái mới nhất.
 */
public interface TokenSubjectResolver {

    Optional<TokenSubject> resolveActive(TokenSubject.SubjectType type, UUID subjectId);
}

package com.badmintonhub.application.auth.port.out;

import com.badmintonhub.application.auth.model.NhanVienCredential;
import com.badmintonhub.application.auth.service.AccessToken;

public interface AccessTokenGenerator {

    AccessToken generate(NhanVienCredential nhanvien);
}


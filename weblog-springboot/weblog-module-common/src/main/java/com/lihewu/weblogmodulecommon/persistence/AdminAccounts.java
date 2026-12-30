package com.lihewu.weblogmodulecommon.persistence;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.lihewu.weblogmodulecommon.persistence.mapper.AdminUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class AdminAccounts {
    private final AdminUserMapper users;

    public Optional<AdminUser> findByUsername(String username) {
        return Optional.ofNullable(users.selectOne(Wrappers.<AdminUser>lambdaQuery()
                .eq(AdminUser::getUsername, username)));
    }

    public Optional<AdminUser> activeSession(long id, int version) {
        return Optional.ofNullable(users.selectOne(Wrappers.<AdminUser>lambdaQuery()
                .select(AdminUser::getId, AdminUser::getUsername, AdminUser::getNickname)
                .eq(AdminUser::getId, id)
                .eq(AdminUser::getEnabled, true)
                .eq(AdminUser::getSessionVersion, version)));
    }
}

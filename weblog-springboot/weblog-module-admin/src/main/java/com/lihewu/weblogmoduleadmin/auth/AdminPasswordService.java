package com.lihewu.weblogmoduleadmin.auth;

import com.lihewu.weblogmodulecommon.aspect.ApiOperationLog;
import com.lihewu.weblogmodulecommon.persistence.AdminUser;
import com.lihewu.weblogmodulecommon.persistence.mapper.AdminUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.CharBuffer;
import java.nio.charset.StandardCharsets;

@Service
@RequiredArgsConstructor
public class AdminPasswordService {
    public static final String USERNAME = "[A-Za-z0-9._-]{3,48}";
    private final AdminUserMapper users;
    private final PasswordEncoder encoder;

    @Transactional
    @ApiOperationLog(description = "初始化首位管理员")
    public void initialize(String username, String nickname, char[] password) {
        if (!username.matches(USERNAME) || nickname.isBlank() || nickname.length() > 60) {
            throw new IllegalArgumentException("用户名需为 3～48 位英文字母、数字、点、横线或下划线，昵称为 1～60 个字符。");
        }
        String hash = encode(password);
        // 用同一事务锁住首行和空表间隙，避免两个控制台同时初始化。
        if (users.lockFirst() != null) {
            throw new IllegalStateException("管理员已经存在，未修改任何账号。请使用重置入口。");
        }
        AdminUser user = new AdminUser();
        user.setUsername(username);
        user.setNickname(nickname);
        user.setPasswordHash(hash);
        users.insert(user);
    }

    @Transactional
    @ApiOperationLog(description = "重置管理员密码")
    public void reset(String username, char[] password) {
        if (!username.matches(USERNAME)) throw new IllegalArgumentException("用户名格式有误。");
        int rows = users.resetPassword(username, encode(password));
        if (rows != 1) throw new IllegalStateException("没有找到对应账号，未重置密码。");
    }

    private String encode(char[] password) {
        CharBuffer input = CharBuffer.wrap(password);
        if (Character.codePointCount(input, 0, input.length()) < 12
                || input.chars().allMatch(Character::isWhitespace)
                || input.chars().anyMatch(Character::isISOControl)
                || StandardCharsets.UTF_8.encode(input.duplicate()).remaining() > 72) {
            throw new IllegalArgumentException("密码至少 12 个字符，UTF-8 不超过 72 字节，不能全为空白或含控制字符。");
        }
        return encoder.encode(input);
    }
}

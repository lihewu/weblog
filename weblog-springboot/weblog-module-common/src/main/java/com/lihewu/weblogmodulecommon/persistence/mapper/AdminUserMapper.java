package com.lihewu.weblogmodulecommon.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lihewu.weblogmodulecommon.persistence.AdminUser;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

public interface AdminUserMapper extends BaseMapper<AdminUser> {
    @Select("SELECT id FROM admin_user ORDER BY id LIMIT 1 FOR UPDATE")
    Long lockFirst();

    @Update("""
            UPDATE admin_user SET password_hash = #{hash}, session_version = session_version + 1
            WHERE username = #{username}
            """)
    int resetPassword(@Param("username") String username, @Param("hash") String hash);
}

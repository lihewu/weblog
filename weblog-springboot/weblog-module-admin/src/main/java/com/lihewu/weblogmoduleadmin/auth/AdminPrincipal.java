package com.lihewu.weblogmoduleadmin.auth;

import java.io.Serializable;

// Session 中不保存账号实体、密码或哈希。
public record AdminPrincipal(long id, int version) implements Serializable {
}

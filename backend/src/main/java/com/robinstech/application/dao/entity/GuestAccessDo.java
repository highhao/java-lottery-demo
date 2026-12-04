package com.robinstech.application.dao.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

/** 僅保存訪客憑證雜湊，避免資料庫保存可直接使用的憑證。 */
@Entity
@Table(name = "guest_access")
@Getter
@NoArgsConstructor
public class GuestAccessDo {
    @Id
    private String tokenHash;
    @Column(nullable = false)
    private String principal;
    @Column(nullable = false)
    private Instant expiresAt;

    public GuestAccessDo(final String tokenHash, final String principal, final Instant expiresAt) {
        this.tokenHash = tokenHash;
        this.principal = principal;
        this.expiresAt = expiresAt;
    }
}

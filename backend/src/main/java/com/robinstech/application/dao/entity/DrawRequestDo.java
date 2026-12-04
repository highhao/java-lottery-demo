package com.robinstech.application.dao.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "draw_request")
@Getter
@NoArgsConstructor
public class DrawRequestDo {
    @Id
    private UUID id;
    @Column(name = "campaign_id", nullable = false)
    private Long campaignId;
    @Column(nullable = false)
    private String username;
    @Column(name = "draw_count", nullable = false)
    private int drawCount;
    @Column(name = "created_at", insertable = false, updatable = false)
    private Instant createdAt;
}

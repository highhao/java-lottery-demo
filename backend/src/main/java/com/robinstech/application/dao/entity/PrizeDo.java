package com.robinstech.application.dao.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "prize")
@Getter
@NoArgsConstructor
public class PrizeDo {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "campaign_id", nullable = false)
    private Long campaignId;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private int weight;

    @Column(nullable = false)
    private int stock;

    @Builder
    public PrizeDo(final Long campaignId, final String name, final int weight, final int stock) {
        this.campaignId = campaignId;
        this.name = name;
        this.weight = weight;
        this.stock = stock;
    }
}

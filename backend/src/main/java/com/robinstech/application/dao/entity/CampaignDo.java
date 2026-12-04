package com.robinstech.application.dao.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "campaign")
@Getter
@NoArgsConstructor
public class CampaignDo {
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "campaign_id_generator")
    @SequenceGenerator(name = "campaign_id_generator", sequenceName = "campaign_id_seq", allocationSize = 1)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private boolean active;

    @Column(name = "owner_username")
    private String ownerUsername;

    @Column(name = "no_prize_probability", nullable = false)
    private int noPrizeProbability;

    @Column(name = "max_draws_per_user", nullable = false)
    private int maxDrawsPerUser;

    @Builder
    public CampaignDo(final String name, final boolean active, final String ownerUsername,
                      final int noPrizeProbability, final int maxDrawsPerUser) {
        this.name = name;
        this.active = active;
        this.ownerUsername = ownerUsername;
        this.noPrizeProbability = noPrizeProbability;
        this.maxDrawsPerUser = maxDrawsPerUser;
    }
}

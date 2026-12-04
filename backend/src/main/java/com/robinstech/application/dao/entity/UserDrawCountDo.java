package com.robinstech.application.dao.entity;

import com.robinstech.application.dao.entity.id.UserDrawCountId;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "user_draw_count")
@IdClass(UserDrawCountId.class)
@Getter
@NoArgsConstructor
public class UserDrawCountDo {
    @Id
    @Column(name = "campaign_id")
    private Long campaignId;
    @Id
    private String username;
    @Column(name = "used_count", nullable = false)
    private int usedCount;
}

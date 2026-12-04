package com.robinstech.application.dao.entity;

import com.robinstech.application.dao.entity.id.DrawResultId;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Entity
@Table(name = "draw_result")
@IdClass(DrawResultId.class)
@Getter
@NoArgsConstructor
public class DrawResultDo {
    @Id
    @Column(name = "request_id")
    private UUID requestId;
    @Id
    private Integer sequence;
    @Column(name = "prize_id")
    private Long prizeId;
    @Column(name = "prize_name", nullable = false)
    private String prizeName;
}

package com.robinstech.application.dao.entity.id;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.UUID;

@Data
@NoArgsConstructor
public class DrawResultId implements Serializable {
    private UUID requestId;
    private Integer sequence;
}

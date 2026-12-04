package com.robinstech.application.dao.entity.id;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@NoArgsConstructor
public class UserDrawCountId implements Serializable {
    private Long campaignId;
    private String username;
}

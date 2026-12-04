package com.robinstech.application.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

/** 穩定錯誤代碼與 HTTP 狀態；訊息由語系資源提供。 */
@Getter
@RequiredArgsConstructor
public enum ErrorCodeEnum {
    INVALID_REQUEST("SYS_002", HttpStatus.BAD_REQUEST),
    NOT_FOUND("SYS_003", HttpStatus.NOT_FOUND),
    FORBIDDEN("AUTH_002", HttpStatus.FORBIDDEN),
    INTERNAL_ERROR("SYS_001", HttpStatus.INTERNAL_SERVER_ERROR),
    DUPLICATE_PROBABILITY("LOT_001", HttpStatus.CONFLICT),
    STOCK_CHANGED("LOT_002", HttpStatus.CONFLICT),
    RESERVED_PRIZE_NAME("LOT_003", HttpStatus.CONFLICT),
    DUPLICATE_PRIZE_NAME("LOT_004", HttpStatus.CONFLICT),
    CAMPAIGN_NAME_EXISTS("LOT_005", HttpStatus.CONFLICT),
    INVALID_CREDENTIALS("AUTH_001", HttpStatus.UNAUTHORIZED),
    UNAUTHENTICATED("AUTH_003", HttpStatus.UNAUTHORIZED),
    CAMPAIGN_UNAVAILABLE("LOT_006", HttpStatus.NOT_FOUND),
    REQUEST_STATE_INVALID("LOT_007", HttpStatus.INTERNAL_SERVER_ERROR),
    REQUEST_CONFLICT("LOT_008", HttpStatus.CONFLICT),
    NO_PRIZES("LOT_009", HttpStatus.CONFLICT),
    DRAW_LIMIT_EXCEEDED("LOT_010", HttpStatus.CONFLICT),
    INVALID_PROBABILITY("LOT_011", HttpStatus.CONFLICT),
    FORBIDDEN_ACTIVITY("LOT_012", HttpStatus.FORBIDDEN);

    private final String code;
    private final HttpStatus status;
}

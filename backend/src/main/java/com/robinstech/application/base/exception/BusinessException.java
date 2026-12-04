package com.robinstech.application.base.exception;

import com.robinstech.application.enums.ErrorCodeEnum;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class BusinessException extends RuntimeException {
    private final String code;
    private final HttpStatus status;
    public BusinessException(final ErrorCodeEnum errorCode) {
        super(errorCode.getCode());
        this.code = errorCode.getCode();
        this.status = errorCode.getStatus();
    }
}

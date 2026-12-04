package com.robinstech.application.configuration.exception;

import com.robinstech.application.base.dto.ResponseDto;
import com.robinstech.application.base.exception.BusinessException;
import com.robinstech.application.enums.ErrorCodeEnum;

import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import lombok.RequiredArgsConstructor;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.stream.Collectors;

@Slf4j
@RequiredArgsConstructor
@RestControllerAdvice
public class ExceptionController {
    private final MessageSource messageSource;
    @ExceptionHandler(BusinessException.class)
    ResponseEntity<ResponseDto<Void>> business(final BusinessException exception) {
        return ResponseEntity.status(exception.getStatus()).body(ResponseDto.failure(exception.getCode(), message(exception.getCode())));
    }
    /** 不回傳使用者輸入值，避免將密碼等敏感資料包含在錯誤回應中。 */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ResponseDto<Void>> validation(final MethodArgumentNotValidException exception) {
        final String message = exception.getBindingResult().getFieldErrors().stream()
                .map(error -> switch (error.getField()) {
                    case "username" -> message("account.username.invalid");
                    case "password" -> message("account.password.invalid");
                    default -> message(ErrorCodeEnum.INVALID_REQUEST.getCode());
                })
                .distinct().sorted().collect(Collectors.joining("；"));
        return ResponseEntity.badRequest().body(ResponseDto.failure(ErrorCodeEnum.INVALID_REQUEST.getCode(),
                message.isBlank() ? message(ErrorCodeEnum.INVALID_REQUEST.getCode()) : message));
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class,
            ConstraintViolationException.class})
    ResponseEntity<ResponseDto<Void>> invalid() {
        return failure(ErrorCodeEnum.INVALID_REQUEST);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    ResponseEntity<ResponseDto<Void>> notFound() {
        return failure(ErrorCodeEnum.NOT_FOUND);
    }

    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<ResponseDto<Void>> forbidden() {
        return failure(ErrorCodeEnum.FORBIDDEN);
    }
    @ExceptionHandler(Exception.class)
    ResponseEntity<ResponseDto<Void>> unexpected(final Exception exception) {
        log.error("Lottery request failed", exception);
        return failure(ErrorCodeEnum.INTERNAL_ERROR);
    }

    private ResponseEntity<ResponseDto<Void>> failure(final ErrorCodeEnum error) {
        return ResponseEntity.status(error.getStatus()).body(ResponseDto.failure(error.getCode(), message(error.getCode())));
    }

    private String message(final String key) {
        return messageSource.getMessage(key, null, key, LocaleContextHolder.getLocale());
    }
}

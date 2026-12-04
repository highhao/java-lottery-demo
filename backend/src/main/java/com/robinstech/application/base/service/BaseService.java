package com.robinstech.application.base.service;

import com.robinstech.application.base.dto.ResponseDto;

/** API 統一服務流程：處理資料，再產生回應。 */
public abstract class BaseService<RequestInput, ResponseOutput> {
    public final ResponseDto<ResponseOutput> request() {
        return request(null);
    }

    public final ResponseDto<ResponseOutput> request(final RequestInput input) {
        return generateResult(processData(input));
    }

    protected abstract ResponseOutput processData(RequestInput input);

    protected ResponseDto<ResponseOutput> generateResult(final ResponseOutput data) {
        return ResponseDto.success(data);
    }
}

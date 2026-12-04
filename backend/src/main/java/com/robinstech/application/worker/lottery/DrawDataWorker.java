package com.robinstech.application.worker.lottery;

import com.robinstech.application.base.exception.BusinessException;
import com.robinstech.application.dao.entity.DrawRequestDo;
import com.robinstech.application.dao.entity.DrawResultDo;
import com.robinstech.application.dao.projection.DrawSummaryProjection;
import com.robinstech.application.dao.repository.DrawRequestRepository;
import com.robinstech.application.dao.repository.DrawResultRepository;
import com.robinstech.application.dao.repository.UserDrawCountRepository;
import com.robinstech.application.enums.ErrorCodeEnum;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** 抽獎請求、使用次數與結果資料。 */
@RequiredArgsConstructor
@Component
public class DrawDataWorker {
    private final UserDrawCountRepository userDrawCounts;
    private final DrawRequestRepository requests;
    private final DrawResultRepository results;

    public record Request(long campaignId, String username, int count) {
    }

    public record Result(Long prizeId, String prizeName) { }

    public boolean reserveRequest(final UUID id, final long campaignId, final String username, final int count) {
        return requests.reserve(id, campaignId, username, count) == 1;
    }

    public Request request(final UUID id) {
        return findRequest(id).orElseThrow(() -> new BusinessException(ErrorCodeEnum.REQUEST_STATE_INVALID));
    }

    public Optional<Request> findRequest(final UUID id) {
        return requests.findById(id).map(this::toRequest);
    }

    public boolean consumeDraws(final long id, final String username, final int count, final int limit) {
        return userDrawCounts.consume(id, username, count, limit) == 1;
    }

    public void saveResult(final UUID id, final int sequence, final Long prizeId, final String name) {
        results.insertResult(id, sequence, prizeId, name);
    }

    public List<Result> results(final UUID id) {
        return results.findByRequestIdOrderBySequenceAsc(id).stream()
                .map(result -> new Result(result.getPrizeId(), result.getPrizeName())).toList();
    }

    public int remaining(final long id, final String username, final int limit) {
        final int used = userDrawCounts.findByCampaignIdAndUsername(id, username)
                .map(value -> value.getUsedCount()).orElse(0);
        return Math.max(0, limit - used);
    }

    public List<DrawRequestDo> history(final long campaignId, final String username, final int page) {
        return requests.history(campaignId, username, (long) page * 10);
    }

    public List<DrawSummaryProjection> summaries(final List<UUID> ids) {
        return ids.isEmpty() ? List.of() : results.summaries(ids);
    }

    public List<DrawResultDo> details(final long campaignId, final String username, final UUID requestId, final int page) {
        if (!requests.existsByIdAndCampaignIdAndUsername(requestId, campaignId, username)) {
            throw new BusinessException(ErrorCodeEnum.NOT_FOUND);
        }
        return results.details(requestId, (long) page * 10);
    }

    private Request toRequest(final DrawRequestDo request) {
        return new Request(request.getCampaignId(), request.getUsername(), request.getDrawCount());
    }
}

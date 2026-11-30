package kr.co.ktscholarship.backend.request;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import kr.co.ktscholarship.backend.common.exception.BusinessException;
import kr.co.ktscholarship.backend.common.exception.ErrorCode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 공개한 요청의 대상 다시 맞추기. 공개 순간에는 그때의 재학생만 대상이 되므로,
 * 공개 뒤 등록했거나 휴학에서 재학으로 바뀐 장학생을 공개 때와 같은 조건으로 더한다. 빼지는 않는다.
 */
@Service
public class RequestTargetSyncService {

    private final RequestPublishRepository repository;

    public RequestTargetSyncService(RequestPublishRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public RequestTargetSyncResponse sync(long requestId) {
        // 공개와 같은 행 잠금: 동시에 두 번 눌러도 같은 장학생이 두 번 들어가지 않는다
        var request = repository.lockForPublish(requestId)
            .orElseThrow(() -> new BusinessException(ErrorCode.REQUEST_NOT_FOUND));
        // 작성 중이면 공개할 때 대상이 정해지고, 마감됐으면 새 장학생의 첫 제출을 받지 않는다
        if (request.status() != RequestStatus.IN_PROGRESS) {
            throw new BusinessException(ErrorCode.REQUEST_NOT_IN_PROGRESS);
        }
        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        int added = repository.insertTargets(requestId, request.programId(), request.cohortId(), now);
        return new RequestTargetSyncResponse(requestId, added, repository.countTargets(requestId));
    }
}

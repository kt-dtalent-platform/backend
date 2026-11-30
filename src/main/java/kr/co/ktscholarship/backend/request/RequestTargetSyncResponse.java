package kr.co.ktscholarship.backend.request;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "RequestTargetSyncResponse")
public record RequestTargetSyncResponse(
    long id,
    @Schema(description = "이번에 새로 대상이 된 장학생 수 (0이면 이미 모두 대상)") int addedCount,
    @Schema(description = "추가 뒤 전체 대상 장학생 수") int targetCount
) {
}

package kr.co.ktscholarship.backend.request;

import io.swagger.v3.oas.annotations.tags.Tag;
import kr.co.ktscholarship.backend.config.OpenApiConfig;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import kr.co.ktscholarship.backend.auth.security.CurrentUserId;
import kr.co.ktscholarship.backend.common.response.ApiResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = OpenApiConfig.TAG_REQUEST)
@RestController
public class RequestController {

    private final RequestListRepository listRepository;
    private final RequestService requestService;
    private final RequestPublishService publishService;
    private final RequestTargetSyncService targetSyncService;

    public RequestController(RequestListRepository listRepository, RequestService requestService,
                             RequestPublishService publishService,
                             RequestTargetSyncService targetSyncService) {
        this.listRepository = listRepository;
        this.requestService = requestService;
        this.publishService = publishService;
        this.targetSyncService = targetSyncService;
    }

    @Operation(
        summary = "요청 목록 조회",
        description = """
            요청 목록과 요청별 제출 현황을 조회합니다. 담당자 전용 API이며, MVP에서는 전체 요청을 조회합니다.
            기본 정렬: 진행 중 → 작성 중 → 마감, 같은 상태 안에서는 최신 생성순. sort로 열 정렬(값이 같으면 기본 순서).
            submittedCount는 작성 중(DRAFT)이 아닌 제출 수(보완 필요 포함)이고, 미제출은 targetCount - submittedCount입니다.""",
        responses = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "조회 성공"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                responseCode = "400", description = "INVALID_REQUEST - status, sort, page, page_size 값이 올바르지 않습니다."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                responseCode = "401", description = "UNAUTHORIZED - 인증 정보가 없거나 만료되었습니다."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                responseCode = "403", description = "ACCESS_DENIED - 담당자 권한이 필요합니다.")
        }
    )
    @GetMapping(value = "/v1/requests", produces = MediaType.APPLICATION_JSON_VALUE)
    public ApiResponse<RequestListResponse> getRequests(
        @Parameter(description = "프로그램 필터")
        @RequestParam(name = "programId", required = false) @Positive Long programId,
        @Parameter(description = "기수 필터. 프로그램 전체 대상 요청은 기수 필터에 걸리지 않습니다.")
        @RequestParam(name = "cohortId", required = false) @Positive Long cohortId,
        @Parameter(description = "요청 상태. 없으면 전체")
        @RequestParam(name = "status", required = false) RequestStatus status,
        @Parameter(description = "열 정렬 `항목,방향`. 항목: title, status(진행 중→작성 중→마감), closesAt. 방향: asc, desc. "
            + "없으면 기본 순서, 마감일 없는 요청은 방향과 상관없이 맨 뒤", example = "closesAt,asc")
        @RequestParam(name = "sort", required = false)
        @Pattern(regexp = "(title|status|closesAt),(asc|desc)") String sort,
        @RequestParam(name = "page", defaultValue = "1") @Min(1) int page,
        @RequestParam(name = "page_size", defaultValue = "20") @Min(1) @Max(100) int pageSize,
        HttpServletRequest request
    ) {
        return ApiResponse.success(
            listRepository.findAll(programId, cohortId, status, sort, page, pageSize), request.getRequestURI()
        );
    }

    @Operation(
        summary = "요청 상세 조회",
        description = """
            작성 중인 요청 고치기 화면에 채울 요청 정보를 조회합니다. 담당자 전용 API입니다.
            공개된 요청도 조회됩니다(status로 구분). 수정 가능 여부는 수정 API에서 검사합니다.
            제출 집계는 제출 현황 API에서 제공합니다.""",
        responses = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "조회 성공"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                responseCode = "400", description = "INVALID_REQUEST - requestId가 올바르지 않습니다."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                responseCode = "401", description = "UNAUTHORIZED - 인증 정보가 없거나 만료되었습니다."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                responseCode = "403", description = "ACCESS_DENIED - 담당자 권한이 필요합니다."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                responseCode = "404", description = "REQUEST_NOT_FOUND - 요청을 찾을 수 없습니다.")
        }
    )
    @GetMapping(value = "/v1/requests/{requestId}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ApiResponse<RequestDetailResponse> getRequest(
        @PathVariable("requestId") @Positive long requestId,
        HttpServletRequest request
    ) {
        return ApiResponse.success(requestService.getDetail(requestId), request.getRequestURI());
    }

    @Operation(
        summary = "요청 만들기",
        description = """
            요청을 작성 중(DRAFT)으로 저장합니다. 담당자 전용 API이며, 장학생에게는 공개 전까지 보이지 않습니다.
            cohortId가 null이면 프로그램 전체 대상입니다. 입력 항목은 공개할 때 템플릿에서 복사합니다.""",
        responses = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "생성 성공"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                responseCode = "400", description = """
                    INVALID_REQUEST - 본문 형식이 틀렸거나, 없는 프로그램·그 프로그램 소속이 아닌 기수·
                    없거나 사용하지 않는 템플릿·지난 마감 시각입니다. details에 필드 이름이 담깁니다."""),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                responseCode = "401", description = "UNAUTHORIZED - 인증 정보가 없거나 만료되었습니다."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                responseCode = "403", description = "ACCESS_DENIED - 담당자 권한이 필요합니다.")
        }
    )
    @PostMapping(value = "/v1/requests", consumes = MediaType.APPLICATION_JSON_VALUE,
        produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<RequestSaveResponse> createRequest(
        @CurrentUserId Long managerId,
        @Valid @RequestBody RequestSaveRequest body,
        HttpServletRequest request
    ) {
        return ApiResponse.success(requestService.create(managerId, body), request.getRequestURI());
    }

    @Operation(
        summary = "작성 중인 요청 고치기",
        description = """
            작성 중(DRAFT)인 요청을 고칩니다. 담당자 전용 API입니다.
            본문은 요청 만들기와 같고, 폼 전체를 보냅니다(보낸 값으로 모두 바뀝니다).""",
        responses = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "수정 성공"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                responseCode = "400", description = "INVALID_REQUEST - 요청 만들기와 같은 검사입니다. details에 필드 이름이 담깁니다."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                responseCode = "401", description = "UNAUTHORIZED - 인증 정보가 없거나 만료되었습니다."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                responseCode = "403", description = "ACCESS_DENIED - 담당자 권한이 필요합니다."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                responseCode = "404", description = "REQUEST_NOT_FOUND - 요청을 찾을 수 없습니다."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                responseCode = "409", description = "REQUEST_NOT_EDITABLE - 이미 공개되었거나 마감된 요청입니다.")
        }
    )
    @PatchMapping(value = "/v1/requests/{requestId}", consumes = MediaType.APPLICATION_JSON_VALUE,
        produces = MediaType.APPLICATION_JSON_VALUE)
    public ApiResponse<RequestSaveResponse> updateRequest(
        @PathVariable("requestId") @Positive long requestId,
        @Valid @RequestBody RequestSaveRequest body,
        HttpServletRequest request
    ) {
        return ApiResponse.success(requestService.update(requestId, body), request.getRequestURI());
    }

    @Operation(
        summary = "요청 공개",
        description = """
            작성 중(DRAFT)인 요청을 공개해 진행 중(IN_PROGRESS)으로 바꿉니다. 담당자 전용 API이며, 본문은 없습니다.
            공개하는 순간 템플릿 항목을 이 요청의 입력 항목으로 복사하고, 대상 장학생을 확정합니다.
            대상: 기수를 지정했으면 그 기수, 아니면 프로그램의 모든 기수에서 재학(ENROLLED) 중인 장학생.
            공개 뒤 등록된 장학생은 대상 다시 맞추기(POST /v1/requests/{requestId}/targets/sync)로 추가합니다.""",
        responses = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "공개 성공"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                responseCode = "400", description = "INVALID_REQUEST - requestId가 올바르지 않습니다."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                responseCode = "401", description = "UNAUTHORIZED - 인증 정보가 없거나 만료되었습니다."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                responseCode = "403", description = "ACCESS_DENIED - 담당자 권한이 필요합니다."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                responseCode = "404", description = "REQUEST_NOT_FOUND - 요청을 찾을 수 없습니다."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                responseCode = "409", description = """
                    REQUEST_NOT_PUBLISHABLE - details로 이유를 알려 줍니다.
                    status: 이미 공개됐거나 마감됨, closesAt: 마감 시각이 지남,
                    fields: 템플릿에 입력 항목이 없음, targets: 대상 장학생이 없음.""")
        }
    )
    @PostMapping(value = "/v1/requests/{requestId}/publish", produces = MediaType.APPLICATION_JSON_VALUE)
    public ApiResponse<RequestPublishResponse> publishRequest(
        @PathVariable("requestId") @Positive long requestId,
        HttpServletRequest request
    ) {
        return ApiResponse.success(publishService.publish(requestId), request.getRequestURI());
    }

    @Operation(
        summary = "대상 다시 맞추기",
        description = """
            진행 중인 요청에 공개 뒤 대상이 될 수 있게 된 장학생을 더합니다. 담당자 전용 API입니다.
            조건은 공개 때와 같습니다: 기수를 지정했으면 그 기수, 아니면 프로그램의 모든 기수에서 재학(ENROLLED) 중이고
            사용 중지·삭제되지 않은 장학생. 공개 뒤 등록했거나 휴학에서 재학으로 바뀐 장학생이 들어갑니다.
            이미 대상인 장학생은 그대로이고, 대상에서 빼지는 않습니다. 여러 번 눌러도 같은 사람이 두 번 들어가지 않습니다.
            새 대상의 마감은 요청 마감과 같습니다.""",
        responses = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "성공 (addedCount가 0이면 더할 사람 없음)"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                responseCode = "400", description = "INVALID_REQUEST - requestId가 올바르지 않습니다."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                responseCode = "401", description = "UNAUTHORIZED - 인증 정보가 없거나 만료되었습니다."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                responseCode = "403", description = "ACCESS_DENIED - 담당자 권한이 필요합니다."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                responseCode = "404", description = "REQUEST_NOT_FOUND - 요청을 찾을 수 없습니다."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                responseCode = "409", description = "REQUEST_NOT_IN_PROGRESS - 작성 중이거나 마감된 요청입니다.")
        }
    )
    @PostMapping(value = "/v1/requests/{requestId}/targets/sync", produces = MediaType.APPLICATION_JSON_VALUE)
    public ApiResponse<RequestTargetSyncResponse> syncTargets(
        @PathVariable("requestId") @Positive long requestId,
        HttpServletRequest request
    ) {
        return ApiResponse.success(targetSyncService.sync(requestId), request.getRequestURI());
    }
}

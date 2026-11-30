package kr.co.ktscholarship.backend.common.exception;

import org.springframework.http.HttpStatus;

public enum ErrorCode {
    DUPLICATE_COHORT(HttpStatus.CONFLICT, "DUPLICATE_COHORT", "같은 이름의 기수가 이미 있습니다."),
    MAIL_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE, "MAIL_UNAVAILABLE", "메일 연결과 공용 발신 주소를 먼저 설정해 주세요."),
    COHORT_NOT_FOUND(HttpStatus.NOT_FOUND, "COHORT_NOT_FOUND", "기수를 찾을 수 없습니다."),
    DUPLICATE_EMAIL(HttpStatus.CONFLICT, "DUPLICATE_EMAIL", "이미 등록된 이메일입니다."),
    DEADLINE_PASSED(HttpStatus.UNPROCESSABLE_CONTENT, "DEADLINE_PASSED", "제출 기한이 지났습니다."),
    ALREADY_SUBMITTED(HttpStatus.UNPROCESSABLE_CONTENT, "ALREADY_SUBMITTED", "이미 제출된 요청입니다."),
    NOT_IN_REVISION(HttpStatus.UNPROCESSABLE_CONTENT, "NOT_IN_REVISION", "보완 요청 상태가 아닙니다."),
    FIELD_NOT_EDITABLE(HttpStatus.BAD_REQUEST, "FIELD_NOT_EDITABLE", "보완 요청되지 않은 항목은 수정할 수 없습니다."),
    INVALID_REQUEST(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", "요청 값이 올바르지 않습니다."),
    VALIDATION_ERROR(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "형식이 올바르지 않은 항목이 있습니다."),
    VERSION_CONFLICT(HttpStatus.CONFLICT, "VERSION_CONFLICT", "다른 화면에서 변경되었습니다. 새로고침 후 다시 시도하세요."),
    FILE_NOT_FOUND(HttpStatus.NOT_FOUND, "FILE_NOT_FOUND", "파일을 찾을 수 없습니다."),
    ANALYSIS_NOT_FOUND(HttpStatus.NOT_FOUND, "ANALYSIS_NOT_FOUND", "분석 결과를 찾을 수 없습니다."),
    FILE_LOCKED(HttpStatus.UNPROCESSABLE_CONTENT, "FILE_LOCKED", "수정할 수 없는 파일입니다."),
    UPLOAD_NOT_FOUND(HttpStatus.BAD_REQUEST, "UPLOAD_NOT_FOUND", "저장소에 파일이 존재하지 않습니다."),
    FILE_MISMATCH(HttpStatus.BAD_REQUEST, "FILE_MISMATCH", "신고한 크기·형식과 실제 파일이 다릅니다."),
    SUBMISSION_LOCKED(HttpStatus.UNPROCESSABLE_CONTENT, "SUBMISSION_LOCKED", "수정할 수 없는 제출입니다."),
    INVALID_EXTENSION(HttpStatus.BAD_REQUEST, "INVALID_EXTENSION", "허용되지 않은 파일 형식입니다."),
    FILE_COUNT_EXCEEDED(HttpStatus.BAD_REQUEST, "FILE_COUNT_EXCEEDED", "첨부 가능한 파일 개수를 초과했습니다."),
    FILE_TOO_LARGE(HttpStatus.CONTENT_TOO_LARGE, "FILE_TOO_LARGE", "허용 용량을 초과했습니다."),
    STORAGE_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE, "STORAGE_UNAVAILABLE", "파일 저장소를 사용할 수 없습니다."),
    RESOURCE_NOT_FOUND(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND", "요청한 리소스를 찾을 수 없습니다."),
    SCHOLAR_NOT_FOUND(HttpStatus.NOT_FOUND, "SCHOLAR_NOT_FOUND", "장학생을 찾을 수 없습니다."),
    REQUEST_NOT_FOUND(HttpStatus.NOT_FOUND, "REQUEST_NOT_FOUND", "요청을 찾을 수 없거나 아직 공개되지 않았습니다."),
    SUBMISSION_NOT_FOUND(HttpStatus.NOT_FOUND, "SUBMISSION_NOT_FOUND", "제출을 찾을 수 없습니다."),
    // 검토(확인 완료·보완 요청)는 제출·재제출 상태에서만 할 수 있다
    SUBMISSION_NOT_REVIEWABLE(HttpStatus.UNPROCESSABLE_CONTENT, "SUBMISSION_NOT_REVIEWABLE", "검토할 수 있는 상태가 아닙니다."),
    NOT_A_TARGET(HttpStatus.FORBIDDEN, "NOT_A_TARGET", "본인이 대상자가 아닌 요청입니다."),
    REQUEST_NOT_EDITABLE(HttpStatus.CONFLICT, "REQUEST_NOT_EDITABLE", "작성 중인 요청만 수정할 수 있습니다."),
    // details: status(작성 중 아님), closesAt(마감 지남), fields(템플릿 항목 없음), targets(대상 장학생 없음)
    REQUEST_NOT_PUBLISHABLE(HttpStatus.CONFLICT, "REQUEST_NOT_PUBLISHABLE", "요청을 공개할 수 없습니다."),
    REQUEST_NOT_IN_PROGRESS(HttpStatus.CONFLICT, "REQUEST_NOT_IN_PROGRESS", "진행 중인 요청에만 대상 장학생을 추가할 수 있습니다."),
    PROGRAM_NOT_FOUND(HttpStatus.NOT_FOUND, "PROGRAM_NOT_FOUND", "프로그램을 찾을 수 없습니다."),
    METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED, "METHOD_NOT_ALLOWED", "허용되지 않은 HTTP 메서드입니다."),
    ACCESS_DENIED(HttpStatus.FORBIDDEN, "ACCESS_DENIED", "접근 권한이 없습니다."),
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "인증 정보가 없거나 만료되었습니다."),
    LOGIN_FAILED(HttpStatus.UNAUTHORIZED, "LOGIN_FAILED", "이메일 또는 비밀번호가 올바르지 않습니다."),
    INVALID_REFRESH_TOKEN(HttpStatus.UNAUTHORIZED, "INVALID_REFRESH_TOKEN", "만료되었거나 이미 사용된 토큰입니다. 다시 로그인해 주세요."),
    ACCOUNT_DISABLED(HttpStatus.FORBIDDEN, "ACCOUNT_DISABLED", "사용할 수 없는 계정입니다."),
    ACCOUNT_LOCKED(HttpStatus.LOCKED, "ACCOUNT_LOCKED", "비밀번호를 5번 틀려 30분 동안 로그인할 수 없습니다. 잠시 후 다시 시도해 주세요."),
    // 401은 "로그인 안 됨"이라 프론트가 로그아웃시키므로, 입력 실수는 400으로 응답한다
    PASSWORD_MISMATCH(HttpStatus.BAD_REQUEST, "PASSWORD_MISMATCH", "현재 비밀번호가 올바르지 않습니다."),
    SAME_AS_CURRENT(HttpStatus.BAD_REQUEST, "SAME_AS_CURRENT", "기존 비밀번호와 동일합니다."),
    INTERNAL_SERVER_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_SERVER_ERROR", "서버 내부 오류가 발생했습니다.");

    private final HttpStatus status;
    private final String code;
    private final String message;

    ErrorCode(HttpStatus status, String code, String message) {
        this.status = status;
        this.code = code;
        this.message = message;
    }

    public HttpStatus status() {
        return status;
    }

    public String code() {
        return code;
    }

    public String message() {
        return message;
    }
}

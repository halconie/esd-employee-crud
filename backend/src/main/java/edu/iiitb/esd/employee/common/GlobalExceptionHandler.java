package edu.iiitb.esd.employee.common;

import com.fasterxml.jackson.databind.JsonMappingException;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

/**
 * Every error leaves the API as an RFC 7807 ProblemDetail:
 *   { "status": 409, "detail": "Legal is full ...", "fieldErrors": { "departmentId": "..." } }
 * Expected errors map to 4xx. Only genuine bugs reach the 500 fallback, which logs them.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /** Business rules: not found, department full, duplicate ID or email, bad photo. */
    @ExceptionHandler(ApiException.class)
    ProblemDetail handleApi(ApiException ex) {
        return problem(ex.getStatus(), ex.getMessage(), ex.getField());
    }

    /** Bean Validation failures on EmployeeRequest. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> errors = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(fe -> errors.putIfAbsent(fe.getField(), fe.getDefaultMessage()));
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Some fields need attention.");
        pd.setProperty("fieldErrors", errors);
        return pd;
    }

    /** Malformed JSON, or a value of the wrong type (e.g. departmentId "abc"). */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    ProblemDetail handleUnreadable(HttpMessageNotReadableException ex) {
        if (ex.getCause() instanceof JsonMappingException jme
                && !jme.getPath().isEmpty()
                && jme.getPath().get(0).getFieldName() != null) {
            String field = jme.getPath().get(0).getFieldName();
            return problem(HttpStatus.BAD_REQUEST, "Invalid value for " + field + ".", field);
        }
        return problem(HttpStatus.BAD_REQUEST, "The request body could not be read. Check that it is valid JSON.", null);
    }

    @ExceptionHandler(MissingServletRequestPartException.class)
    ProblemDetail handleMissingPart(MissingServletRequestPartException ex) {
        return problem(HttpStatus.BAD_REQUEST, "The request is missing the \"" + ex.getRequestPartName() + "\" part.", null);
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    ProblemDetail handleTooLarge(MaxUploadSizeExceededException ex) {
        return problem(HttpStatus.PAYLOAD_TOO_LARGE, "Photograph must be 2 MB or smaller.", "photo");
    }

    @ExceptionHandler(MultipartException.class)
    ProblemDetail handleMultipart(MultipartException ex) {
        return problem(HttpStatus.BAD_REQUEST, "The upload could not be read. Send the form as multipart/form-data.", null);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    ProblemDetail handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        return problem(HttpStatus.BAD_REQUEST, "Invalid value for " + ex.getName() + ".", null);
    }

    /** Raised by @PreAuthorize when a Normal User calls an admin-only endpoint. */
    @ExceptionHandler(AccessDeniedException.class)
    ProblemDetail handleAccessDenied(AccessDeniedException ex) {
        return problem(HttpStatus.FORBIDDEN, "Only an admin can do this.", null);
    }

    /** Safety net: a database constraint fired because two requests raced past our checks. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    ProblemDetail handleIntegrity(DataIntegrityViolationException ex) {
        log.warn("Constraint violation: {}", ex.getMostSpecificCause().getMessage());
        return problem(HttpStatus.CONFLICT,
                "This change clashes with an existing record (duplicate employee ID or email). Reload and try again.", null);
    }

    @ExceptionHandler(PessimisticLockingFailureException.class)
    ProblemDetail handleLock(PessimisticLockingFailureException ex) {
        return problem(HttpStatus.CONFLICT, "Another change to this department is in progress. Try again.", null);
    }

    /**
     * Anything else. Spring's own 4xx exceptions (404 unknown URL, 405 wrong method,
     * 415 wrong content type) carry their status, so they keep it. Real bugs become 500.
     */
    @ExceptionHandler(Exception.class)
    ProblemDetail handleUnexpected(Exception ex) {
        if (ex instanceof ErrorResponse errorResponse) {
            return errorResponse.getBody();
        }
        log.error("Unexpected error", ex);
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, "Something went wrong on the server. The error has been logged.", null);
    }

    private static ProblemDetail problem(HttpStatus status, String detail, String field) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, detail);
        if (field != null) {
            pd.setProperty("fieldErrors", Map.of(field, detail));
        }
        return pd;
    }
}

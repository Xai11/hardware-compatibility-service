package xai11.exceptions;

import java.sql.SQLException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
public class CatalogExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler(CatalogRecordNotFoundException.class)
    public ResponseEntity<ProblemDetail> handleNotFound(CatalogRecordNotFoundException exception) {
        return problem(HttpStatus.NOT_FOUND, "record_not_found", exception.getMessage());
    }

    @ExceptionHandler(CatalogReferenceNotFoundException.class)
    public ResponseEntity<ProblemDetail> handleMissingReference(CatalogReferenceNotFoundException exception) {
        return problem(HttpStatus.UNPROCESSABLE_ENTITY, "reference_not_found", exception.getMessage());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ProblemDetail> handleIntegrityViolation(DataIntegrityViolationException exception) {
        return switch (sqlState(exception)) {
            case "23505" -> problem(HttpStatus.CONFLICT, "duplicate_record",
                    "Запись с такими уникальными значениями уже существует.");
            case "23503" -> problem(HttpStatus.CONFLICT, "foreign_key_conflict",
                    "Операция нарушает связь с другой записью каталога.");
            case "23514" -> problem(HttpStatus.CONFLICT, "check_constraint_violation",
                    "Операция нарушает ограничения каталога. Для внутреннего перехода проверьте владельца и направления портов.");
            default -> problem(HttpStatus.CONFLICT, "integrity_violation",
                    "Операция нарушает целостность каталога.");
        };
    }

    @Override
    protected ResponseEntity<Object> createResponseEntity(
            Object body, HttpHeaders headers, HttpStatusCode status, WebRequest request
    ) {
        if (body instanceof ProblemDetail problem && status.value() == 400) {
            problem.setProperty("code", "invalid_request");
        }
        return super.createResponseEntity(body, headers, status, request);
    }

    private static ResponseEntity<ProblemDetail> problem(HttpStatus status, String code, String detail) {
        ProblemDetail body = ProblemDetail.forStatusAndDetail(status, detail);
        body.setProperty("code", code);
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_PROBLEM_JSON).body(body);
    }

    private static String sqlState(Throwable exception) {
        for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
            if (cause instanceof SQLException sqlException && sqlException.getSQLState() != null) {
                return sqlException.getSQLState();
            }
        }
        return "";
    }
}

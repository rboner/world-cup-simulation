package com.wcsim.api;

import com.wcsim.api.dto.ErrorResponse;
import com.wcsim.api.dto.ResimResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

@ControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<ErrorResponse> notFound(NotFoundException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ErrorResponse.of("NOT_FOUND", e.getMessage()));
    }

    public record CascadeBody(ErrorResponse.ErrorBody error, ResimResponse preview) {}

    @ExceptionHandler(CascadeConfirmationRequired.class)
    public ResponseEntity<CascadeBody> cascade(CascadeConfirmationRequired e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(
                new CascadeBody(new ErrorResponse.ErrorBody("CASCADE_REQUIRED",
                        "Resim will invalidate downstream matches. Confirm to proceed."),
                        new ResimResponse(e.affectedMatchIds, null)));
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ErrorResponse> illegalState(IllegalStateException e) {
        String code = mapIllegalStateCode(e.getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(ErrorResponse.of(code, e.getMessage()));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> illegalArg(IllegalArgumentException e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ErrorResponse.of("BAD_REQUEST", e.getMessage()));
    }

    private String mapIllegalStateCode(String msg) {
        if (msg == null) return "INVALID_STATE";
        String m = msg.toLowerCase();
        if (m.contains("is not pending") || m.contains("live")) return "MATCH_LIVE";
        if (m.contains("simmatchday only valid")) return "STAGE_MISMATCH";
        return "INVALID_STATE";
    }
}

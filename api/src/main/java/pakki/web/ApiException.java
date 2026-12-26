package pakki.web;

import org.springframework.http.HttpStatus;

/** An error the visitor can understand. The code is for the web app, the message is for the screen. */
public class ApiException extends RuntimeException {

    final HttpStatus status;
    final String code;

    private ApiException(HttpStatus status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    static ApiException invalidInput(String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, "INVALID_INPUT", message);
    }

    static ApiException notFound(String message) {
        return new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", message);
    }
}

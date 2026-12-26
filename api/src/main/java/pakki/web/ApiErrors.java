package pakki.web;

import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/** Turns errors into JSON with a code and a plain message. */
@RestControllerAdvice
public class ApiErrors {

    @ExceptionHandler
    ProblemDetail known(ApiException error) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(error.status, error.getMessage());
        problem.setProperty("code", error.code);
        return problem;
    }

    /** Broken JSON, no body, or a value that is not allowed, such as an unknown level. */
    @ExceptionHandler
    ProblemDetail unreadableBody(HttpMessageNotReadableException error) {
        return known(ApiException.invalidInput("The request could not be read. Check the values and try again."));
    }

    /** A path value that is not an ID, such as /api/seasons/abc. No season can have it. */
    @ExceptionHandler
    ProblemDetail badId(MethodArgumentTypeMismatchException error) {
        return known(ApiException.notFound("This does not exist. Check the link."));
    }

    @ExceptionHandler
    ProblemDetail unknownPath(NoResourceFoundException error) {
        return known(ApiException.notFound("This does not exist. Check the link."));
    }
}

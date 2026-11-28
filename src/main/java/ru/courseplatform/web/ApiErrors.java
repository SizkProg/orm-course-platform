package ru.courseplatform.web;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import ru.courseplatform.service.PlatformException;

import java.util.List;

@RestControllerAdvice
public class ApiErrors {
    @ExceptionHandler(PlatformException.class)
    public ProblemDetail rule(PlatformException exception) {
        return ProblemDetail.forStatusAndDetail(exception.status(), exception.getMessage());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail integrity() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                "Запись уже существует или связана с другими данными");
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail validation(MethodArgumentNotValidException exception) {
        ProblemDetail result = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Проверьте поля запроса");
        List<String> fields = exception.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + " — " + error.getDefaultMessage()).toList();
        result.setProperty("errors", fields);
        return result;
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ProblemDetail parameters() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Проверьте параметры и поля запроса");
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ProblemDetail json() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Некорректный JSON или тип поля");
    }
}

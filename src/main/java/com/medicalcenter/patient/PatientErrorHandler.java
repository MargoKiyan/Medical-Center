package com.medicalcenter.patient;

import jakarta.validation.ConstraintViolationException;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice(assignableTypes = PatientController.class)
public class PatientErrorHandler {
    @ExceptionHandler(PatientNotFoundException.class) ProblemDetail notFound() { return problem(HttpStatus.NOT_FOUND,"Пацієнта не знайдено"); }
    @ExceptionHandler(DuplicateCardException.class) ProblemDetail duplicate() { return problem(HttpStatus.CONFLICT,"Номер медичної картки вже існує"); }
    @ExceptionHandler({ConstraintViolationException.class, IllegalArgumentException.class, MethodArgumentNotValidException.class,
            HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    ProblemDetail invalid() { return problem(HttpStatus.BAD_REQUEST,"Перевірте введені дані"); }
    private ProblemDetail problem(HttpStatus status, String detail) { return ProblemDetail.forStatusAndDetail(status,detail); }
}

package com.medicalcenter.management;

import jakarta.validation.ConstraintViolationException;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice(basePackageClasses=UserController.class)
public class ManagementErrorHandler {
    @ExceptionHandler(ManagementException.class) ProblemDetail conflict(ManagementException ex) { return ProblemDetail.forStatusAndDetail(HttpStatusCode.valueOf(ex.status()),ex.getMessage()); }
    @ExceptionHandler({ConstraintViolationException.class, IllegalArgumentException.class, MethodArgumentNotValidException.class, HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    ProblemDetail invalid() { return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,"Перевірте введені дані"); }
}

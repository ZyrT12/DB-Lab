package ru.study.rental.web;

import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;

@RestControllerAdvice
public class ApiErrors {
    @ExceptionHandler(RateLimitException.class)
    @ResponseStatus(HttpStatus.TOO_MANY_REQUESTS)
    Map<String,String> limit(RateLimitException e) { return Map.of("error", e.getMessage()); }
    @ExceptionHandler(NotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    Map<String,String> missing(NotFoundException e) { return Map.of("error", e.getMessage()); }
    @ExceptionHandler({IllegalArgumentException.class, ArithmeticException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    Map<String,String> invalid(RuntimeException e) { return Map.of("error", e.getMessage() == null ? "Некорректные данные" : e.getMessage()); }
    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    Map<String,String> validation(MethodArgumentNotValidException e) { return Map.of("error", "Проверьте обязательные поля, даты, идентификаторы и стоимость."); }
}

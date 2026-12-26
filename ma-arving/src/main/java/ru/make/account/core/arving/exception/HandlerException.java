package ru.make.account.core.arving.exception;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@ControllerAdvice
@Slf4j
public class HandlerException /*extends ResponseEntityExceptionHandler*/ {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<?> notValid(MethodArgumentNotValidException ex, HttpServletRequest request) {
        List<String> errors = new ArrayList<>();
        ex.getAllErrors().forEach(err -> errors.add(err.getDefaultMessage()));
        Map<String, List<String>> result = new HashMap<>();
        result.put("errors", errors);

        // Ошибки валидации должны попадать в логи: иначе остаётся только сообщение клиенту.
        log.warn("Ошибка валидации запроса {} {}: {}", request.getMethod(), request.getRequestURI(), errors);
        return new ResponseEntity<>(result, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler({ProcessException.class})
    public ResponseEntity<?> handleProcessException(ProcessException exception, HttpServletRequest request) {
        // Детали (идентификаторы, названия) остаются только в логах — наружу отдаём стабильный текст.
        log.error("Ошибка выполнения запроса {} {}: {}",
                request.getMethod(), request.getRequestURI(), exception.getClass().getName(), exception);
        return new ResponseEntity<>(
                Map.of("timestamp", LocalDateTime.now(),
                        "error", "Ошибка выполнения операции"),
                HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler({RuntimeException.class})
    public ResponseEntity<?> handleAllUncaughtException(RuntimeException exception,
                                                        HttpServletRequest request) {
        // Один вызов SLF4J со стеком: printStackTrace() писал бы в stderr вне настроенных appender-ов.
        log.error("Непредвиденная ошибка при обработке запроса {} {}: {}",
                request.getMethod(), request.getRequestURI(), exception.getClass().getName(), exception);
        return new ResponseEntity<>(
                Map.of("timestamp", LocalDateTime.now(),
                        "error", "Непредвиденная ошибка"),
                HttpStatus.BAD_REQUEST);
    }
}

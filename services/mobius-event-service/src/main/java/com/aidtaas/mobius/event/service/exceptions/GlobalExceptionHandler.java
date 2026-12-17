//package com.aidtaas.mobius.event.service.exceptions;
//
//import com.aidtaas.mobius.event.service.constants.CommonConstants;
//import lombok.extern.slf4j.Slf4j;
//import org.springframework.http.HttpStatus;
//import org.springframework.http.ResponseEntity;
//import org.springframework.web.bind.annotation.ControllerAdvice;
//import org.springframework.web.bind.annotation.ExceptionHandler;
//import reactor.core.publisher.Mono;
//
//import java.util.Map;
//
//@ControllerAdvice
//@Slf4j
//public class GlobalExceptionHandler {
//
//    @ExceptionHandler(ApiException.class)
//    public Mono<ResponseEntity<Error>> handleApiException(ApiException ex) {
//        return Mono.defer(() -> {
//            if (ex.getRootCause() != null && ex.getRootCause().message() != null) {
//                ex.getError().setRootCause(ex.getRootCause().message());
//            }
//            ex.getError().setTimestamp(System.currentTimeMillis());
//            ex.getError().setOrigin(CommonConstants.SERVICE_NAME);
//
//            log.error("ApiException: {}", ex.getError(), ex);
//            return Mono.just(new ResponseEntity<>(ex.getError(), ex.getError().getHttpStatusCode()));
//        });
//    }
//
//    @ExceptionHandler(Exception.class)
//    public Mono<ResponseEntity<Error>> handleException(Exception ex) {
//        return Mono.defer(() -> {
//            Error error = EventErrors.SERVICE_UNAVAILABLE;
//            error.setRootCause(Map.of("error", ex.getMessage()));
//            error.setTimestamp(System.currentTimeMillis());
//            error.setOrigin(CommonConstants.SERVICE_NAME);
//
//            log.error("Exception: {}", error, ex);
//            return Mono.just(new ResponseEntity<>(error, HttpStatus.SERVICE_UNAVAILABLE));
//        });
//    }
//
//}

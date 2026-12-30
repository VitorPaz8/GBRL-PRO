package com.user.api.adapters.input.handler;

import com.user.api.application.domain.exceptions.InvalidCredentialsException;
import com.user.api.application.domain.exceptions.EmptyCartException;
import com.user.api.application.domain.exceptions.EmailAlreadyExistsException;
import com.user.api.application.domain.exceptions.ProductNotFoundException;
import com.user.api.application.domain.exceptions.UserNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.HandlerMapping;

import java.time.OffsetDateTime;

@Slf4j
@RestControllerAdvice("com.user.api.adapters.input.controller")
public class GlobalHandlerException {

	@ExceptionHandler(ProductNotFoundException.class)
	public ResponseEntity<ErrorResponse> handleUserNotFound(ProductNotFoundException ex, HttpServletRequest req) {
		logHandledException(ex, HttpStatus.NOT_FOUND, req);
		return buildResponse(ex.getMessage(), HttpStatus.NOT_FOUND, req.getRequestURI());
	}

	@ExceptionHandler(UserNotFoundException.class)
	public ResponseEntity<ErrorResponse> handleUserNotFound(UserNotFoundException ex, HttpServletRequest req) {
		logHandledException(ex, HttpStatus.NOT_FOUND, req);
		return buildResponse(ex.getMessage(), HttpStatus.NOT_FOUND, req.getRequestURI());
	}

	@ExceptionHandler(EmailAlreadyExistsException.class)
	public ResponseEntity<ErrorResponse> handleEmailAlreadyExists(EmailAlreadyExistsException ex, HttpServletRequest req) {
		logHandledException(ex, HttpStatus.CONFLICT, req);
		return buildResponse(ex.getMessage(), HttpStatus.CONFLICT, req.getRequestURI());
	}

	@ExceptionHandler(EmptyCartException.class)
	public ResponseEntity<ErrorResponse> handleEmptyCart(EmptyCartException ex, HttpServletRequest req) {
		logHandledException(ex, HttpStatus.BAD_REQUEST, req);
		return buildResponse(ex.getMessage(), HttpStatus.BAD_REQUEST, req.getRequestURI());
	}

	@ExceptionHandler(InvalidCredentialsException.class)
	public ResponseEntity<ErrorResponse> handleInvalidCredentials(InvalidCredentialsException ex, HttpServletRequest req) {
		logHandledException(ex, HttpStatus.UNAUTHORIZED, req);
		return buildResponse(ex.getMessage(), HttpStatus.UNAUTHORIZED, req.getRequestURI());
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException ex, HttpServletRequest req) {
		logHandledException(ex, HttpStatus.BAD_REQUEST, req);
		String message = ex.getBindingResult().getFieldErrors().stream()
				.map(fe -> fe.getField() + ": " + fe.getDefaultMessage())
				.reduce((a, b) -> a + "; " + b)
				.orElse(ex.getMessage());
		return buildResponse(message, HttpStatus.BAD_REQUEST, req.getRequestURI());
	}

	@ExceptionHandler(HttpMessageNotReadableException.class)
	public ResponseEntity<ErrorResponse> handleUnreadable(HttpMessageNotReadableException ex, HttpServletRequest req) {
		logHandledException(ex, HttpStatus.BAD_REQUEST, req);
		return buildResponse("Malformed request", HttpStatus.BAD_REQUEST, req.getRequestURI());
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<ErrorResponse> handleGeneric(Exception ex, HttpServletRequest req) {
		log.error("Unhandled request exception: requestId={} method={} route={} status={} exceptionType={}",
				MDC.get("requestId"), req.getMethod(), routePattern(req),
				HttpStatus.INTERNAL_SERVER_ERROR.value(), ex.getClass().getSimpleName());
		return buildResponse("Internal server error", HttpStatus.INTERNAL_SERVER_ERROR, req.getRequestURI());
	}

	private void logHandledException(Exception ex, HttpStatus status, HttpServletRequest req) {
		log.warn("Request rejected: requestId={} method={} route={} status={} exceptionType={}",
				MDC.get("requestId"), req.getMethod(), routePattern(req), status.value(),
				ex.getClass().getSimpleName());
	}

	private String routePattern(HttpServletRequest req) {
		Object pattern = req.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
		return pattern instanceof String route ? route : "unmatched";
	}

	private ResponseEntity<ErrorResponse> buildResponse(String message, HttpStatus status, String path) {
		ErrorResponse body = new ErrorResponse(OffsetDateTime.now(), status.value(), status.getReasonPhrase(), message, path);
		return ResponseEntity.status(status).body(body);
	}

}

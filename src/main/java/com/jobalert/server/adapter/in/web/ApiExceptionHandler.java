package com.jobalert.server.adapter.in.web;

import com.jobalert.server.adapter.in.web.dto.ErrorResponse;
import com.jobalert.server.domain.exception.AccountBlockedException;
import com.jobalert.server.domain.exception.GoogleUnavailableException;
import com.jobalert.server.domain.exception.InvalidGoogleTokenException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

/** Sends errors as {"error": "..."}, which is what the React app reads. */
@RestControllerAdvice
public class ApiExceptionHandler {

	@ExceptionHandler
	ResponseEntity<ErrorResponse> handle(ResponseStatusException e) {
		return ResponseEntity.status(e.getStatusCode()).body(new ErrorResponse(e.getReason()));
	}

	@ExceptionHandler
	@ResponseStatus(HttpStatus.UNAUTHORIZED)
	ErrorResponse handle(InvalidGoogleTokenException e) {
		return new ErrorResponse(e.getMessage());
	}

	@ExceptionHandler
	@ResponseStatus(HttpStatus.FORBIDDEN)
	ErrorResponse handle(AccountBlockedException e) {
		return new ErrorResponse(e.getMessage());
	}

	@ExceptionHandler
	@ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
	ErrorResponse handle(GoogleUnavailableException e) {
		return new ErrorResponse(e.getMessage());
	}

	@ExceptionHandler
	@ResponseStatus(HttpStatus.BAD_REQUEST)
	ErrorResponse handle(MethodArgumentNotValidException e) {
		return new ErrorResponse(e.getBindingResult().getAllErrors().getFirst().getDefaultMessage());
	}

	@ExceptionHandler
	@ResponseStatus(HttpStatus.BAD_REQUEST)
	ErrorResponse handle(HttpMessageNotReadableException e) {
		return new ErrorResponse("The request body is missing or is not valid JSON.");
	}
}

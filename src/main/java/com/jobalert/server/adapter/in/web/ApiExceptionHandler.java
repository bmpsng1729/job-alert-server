package com.jobalert.server.adapter.in.web;

import com.jobalert.server.adapter.in.web.dto.ErrorResponse;
import com.jobalert.server.domain.exception.AccountBlockedException;
import com.jobalert.server.domain.exception.AgeNotConfirmedException;
import com.jobalert.server.domain.exception.UnderAgeException;
import com.jobalert.server.domain.exception.GoogleUnavailableException;
import com.jobalert.server.domain.exception.InvalidGoogleTokenException;
import com.jobalert.server.domain.exception.InvalidJobException;
import com.jobalert.server.domain.exception.InvalidProfileException;
import com.jobalert.server.domain.exception.JobAlreadyExistsException;
import com.jobalert.server.domain.exception.JobInUseException;
import com.jobalert.server.domain.exception.JobNotFoundException;
import com.jobalert.server.domain.exception.NotAnAdminException;
import com.jobalert.server.domain.exception.ProfileConsentMissingException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.exc.InvalidFormatException;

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
	@ResponseStatus(HttpStatus.FORBIDDEN)
	ErrorResponse handle(ProfileConsentMissingException e) {
		return new ErrorResponse(e.getMessage());
	}

	@ExceptionHandler
	@ResponseStatus(HttpStatus.FORBIDDEN)
	ErrorResponse handle(AgeNotConfirmedException e) {
		return new ErrorResponse(e.getMessage());
	}

	@ExceptionHandler
	@ResponseStatus(HttpStatus.BAD_REQUEST)
	ErrorResponse handle(UnderAgeException e) {
		return new ErrorResponse(e.getMessage());
	}

	@ExceptionHandler
	@ResponseStatus(HttpStatus.BAD_REQUEST)
	ErrorResponse handle(InvalidProfileException e) {
		return new ErrorResponse(e.getMessage());
	}

	@ExceptionHandler
	@ResponseStatus(HttpStatus.NOT_FOUND)
	ErrorResponse handle(JobNotFoundException e) {
		return new ErrorResponse(e.getMessage());
	}

	@ExceptionHandler
	@ResponseStatus(HttpStatus.FORBIDDEN)
	ErrorResponse handle(NotAnAdminException e) {
		return new ErrorResponse(e.getMessage());
	}

	@ExceptionHandler
	@ResponseStatus(HttpStatus.BAD_REQUEST)
	ErrorResponse handle(InvalidJobException e) {
		return new ErrorResponse(e.getMessage());
	}

	@ExceptionHandler
	@ResponseStatus(HttpStatus.CONFLICT)
	ErrorResponse handle(JobAlreadyExistsException e) {
		return new ErrorResponse(e.getMessage());
	}

	@ExceptionHandler
	@ResponseStatus(HttpStatus.CONFLICT)
	ErrorResponse handle(JobInUseException e) {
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

	/** A value in the URL has the wrong type, such as page=abc. */
	@ExceptionHandler
	@ResponseStatus(HttpStatus.BAD_REQUEST)
	ErrorResponse handle(MethodArgumentTypeMismatchException e) {
		return new ErrorResponse(e.getName() + " has an invalid value");
	}

	@ExceptionHandler
	@ResponseStatus(HttpStatus.BAD_REQUEST)
	ErrorResponse handle(HttpMessageNotReadableException e) {
		// Name the field if only its value is wrong, such as a date that does not exist.
		if (e.getCause() instanceof InvalidFormatException cause && !cause.getPath().isEmpty()) {
			String field = cause.getPath().getLast().getPropertyName();
			if (field != null) {
				return new ErrorResponse(field + " has an invalid value");
			}
		}
		return new ErrorResponse("The request body is missing or is not valid JSON.");
	}
}

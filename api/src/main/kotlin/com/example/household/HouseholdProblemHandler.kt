package com.example.household

import com.example.HouseholdApiController
import com.example.controller.HouseholdController
import com.example.auth.dto.ProblemDetails
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.server.ResponseStatusException

/** Converts household API errors to RFC 9457 Problem Details responses. */
@RestControllerAdvice(assignableTypes = [HouseholdApiController::class, HouseholdController::class, HouseholdTaskController::class])
class HouseholdProblemHandler {

    /** Converts expected HTTP errors raised by the household service. */
    @ExceptionHandler(ResponseStatusException::class)
    fun handleStatusException(exception: ResponseStatusException): ResponseEntity<ProblemDetails> {
        val statusCode = exception.statusCode.value()
        val status = HttpStatus.resolve(statusCode)
        return problem(
            status = statusCode,
            title = status?.reasonPhrase ?: "Request failed",
            detail = exception.reason
        )
    }

    /** Returns a Problem Details 400 when a JSON request body cannot be read. */
    @ExceptionHandler(HttpMessageNotReadableException::class)
    fun handleUnreadableRequest(): ResponseEntity<ProblemDetails> = problem(
        status = HttpStatus.BAD_REQUEST.value(),
        title = HttpStatus.BAD_REQUEST.reasonPhrase,
        detail = "The request body is missing or contains invalid JSON."
    )

    /** Hides internal exception details and returns a generic Problem Details 500. */
    @ExceptionHandler(Exception::class)
    fun handleUnexpectedException(): ResponseEntity<ProblemDetails> = problem(
        status = HttpStatus.INTERNAL_SERVER_ERROR.value(),
        title = HttpStatus.INTERNAL_SERVER_ERROR.reasonPhrase,
        detail = "An unexpected error occurred."
    )

    private fun problem(status: Int, title: String, detail: String?): ResponseEntity<ProblemDetails> {
        val body = ProblemDetails(
            type = "about:blank",
            title = title,
            status = status,
            detail = detail
        )
        return ResponseEntity.status(status)
            .contentType(MediaType.APPLICATION_PROBLEM_JSON)
            .body(body)
    }
}

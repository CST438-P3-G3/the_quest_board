package com.example.auth

import com.example.auth.dto.ProblemDetails
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

// Converts Google sign in errors into the API error format
@RestControllerAdvice
class GoogleAuthExceptionHandler {

    // Returns unauthorized when Google rejects the sign in request
    @ExceptionHandler(GoogleSignInRejectedException::class)
    fun handleGoogleSignInRejected(
        exception: GoogleSignInRejectedException
    ): ResponseEntity<ProblemDetails> {

        // Defines the response status for a rejected sign in
        val status = HttpStatus.UNAUTHORIZED

        // Creates the error response returned to the application
        val problem = ProblemDetails(
            type = "https://thequestboard.example/problems/google_sign_in_rejected",
            title = "Google sign in rejected",
            status = status.value(),
            detail = exception.message
        )

        // Sends the error response as problem JSON
        return ResponseEntity
            .status(status)
            .contentType(MediaType.APPLICATION_PROBLEM_JSON)
            .body(problem)
    }
}
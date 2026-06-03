package com.gscotrim.mate.shared.exceptions

import com.fasterxml.jackson.databind.JsonMappingException
import com.fasterxml.jackson.module.kotlin.KotlinInvalidNullException
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.validation.BindingResult
import org.springframework.validation.FieldError
import org.springframework.web.bind.MethodArgumentNotValidException

class GlobalExceptionHandlerTest {

    private val handler = GlobalExceptionHandler()

    @Test
    fun `handleInvalidCredentials returns ErrorResponse with exception message`() {
        val ex = InvalidCredentialsException()
        val response = handler.handleInvalidCredentials(ex)

        assertEquals("Invalid email or password.", response.message)
    }

    @Test
    fun `handleEmailAlreadyRegistered returns ErrorResponse with exception message`() {
        val ex = EmailAlreadyRegisteredException()
        val response = handler.handleEmailAlreadyRegistered(ex)

        assertEquals("Email already in use.", response.message)
    }

    @Test
    fun `handleOAuthExchangeFailed returns generic ErrorResponse`() {
        val ex = OAuthExchangeFailedException()
        val response = handler.handleOAuthExchangeFailed(ex)

        assertEquals("Authentication failed.", response.message)
    }

    @Test
    fun `handleUnreadableMessage returns field name when cause is KotlinInvalidNullException`() {
        val cause = mock(KotlinInvalidNullException::class.java)
        `when`(cause.path).thenReturn(listOf(JsonMappingException.Reference(null, "password")))
        val ex = mock(HttpMessageNotReadableException::class.java)
        `when`(ex.cause).thenReturn(cause)

        val response = handler.handleUnreadableMessage(ex)

        assertEquals("password: must not be missing", response.message)
    }

    @Test
    fun `handleUnreadableMessage returns generic message when cause is unrelated`() {
        val ex = mock(HttpMessageNotReadableException::class.java)
        `when`(ex.cause).thenReturn(null)

        val response = handler.handleUnreadableMessage(ex)

        assertEquals("Invalid request body", response.message)
    }

    @Test
    fun `handleValidationErrors returns ErrorResponse with field error messages`() {
        val bindingResult = mock(BindingResult::class.java)
        `when`(bindingResult.fieldErrors).thenReturn(listOf(
            FieldError("loginRequest", "email", "must not be blank")
        ))
        val ex = mock(MethodArgumentNotValidException::class.java)
        `when`(ex.bindingResult).thenReturn(bindingResult)

        val response = handler.handleValidationErrors(ex)

        assertEquals("email: must not be blank", response.message)
    }

    @Test
    fun `handleDataIntegrityViolation returns generic ErrorResponse without leaking details`() {
        val ex = DataIntegrityViolationException("violation of constraint users_email_key")

        val response = handler.handleDataIntegrityViolation(ex)

        assertEquals("Internal server error.", response.message)
    }
}
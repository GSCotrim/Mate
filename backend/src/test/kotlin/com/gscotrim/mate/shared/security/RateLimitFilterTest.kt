package com.gscotrim.mate.shared.security

import com.gscotrim.mate.user.controller.UserController
import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.times
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.springframework.http.HttpStatus
import org.springframework.mock.web.MockHttpServletResponse

class RateLimitFilterTest {

    private val capacity = 3L
    private val periodSeconds = 60L
    private val filter = RateLimitFilter(capacity, periodSeconds)

    @Test
    fun `passes through requests on non-rate-limited paths without consuming a token`() {
        val request = mockRequest(path = "/api/v1/users/me", ip = "1.2.3.4")
        val response = MockHttpServletResponse()
        val chain = mock<FilterChain>()

        repeat(10) {
            filter.doFilter(request, response, chain)
        }

        verify(chain, times(10)).doFilter(request, response)
        assertEquals(HttpStatus.OK.value(), response.status)
    }

    @Test
    fun `passes through non-POST requests on rate-limited paths without consuming a token`() {
        val getRequest = mockRequest(path = UserController.LOGIN_PATH, ip = "1.2.3.4", method = "GET")
        val chain = mock<FilterChain>()

        repeat(capacity.toInt() * 5) {
            filter.doFilter(getRequest, MockHttpServletResponse(), chain)
        }

        val postRequest = mockRequest(path = UserController.LOGIN_PATH, ip = "1.2.3.4")
        val finalResponse = MockHttpServletResponse()
        filter.doFilter(postRequest, finalResponse, chain)

        assertEquals(HttpStatus.OK.value(), finalResponse.status)
    }

    @Test
    fun `passes through up to capacity on rate-limited paths`() {
        val request = mockRequest(path = UserController.LOGIN_PATH, ip = "1.2.3.4")
        val response = MockHttpServletResponse()
        val chain = mock<FilterChain>()

        repeat(capacity.toInt()) {
            filter.doFilter(request, response, chain)
        }

        verify(chain, times(capacity.toInt())).doFilter(request, response)
        assertEquals(HttpStatus.OK.value(), response.status)
    }

    @Test
    fun `returns 429 when capacity is exhausted`() {
        val request = mockRequest(path = UserController.LOGIN_PATH, ip = "1.2.3.4")
        val chain = mock<FilterChain>()

        repeat(capacity.toInt()) {
            filter.doFilter(request, MockHttpServletResponse(), chain)
        }

        val finalResponse = MockHttpServletResponse()
        filter.doFilter(request, finalResponse, chain)

        assertEquals(HttpStatus.TOO_MANY_REQUESTS.value(), finalResponse.status)
        assertEquals("application/json", finalResponse.contentType)
        assertEquals("""{"message":"Too many requests"}""", finalResponse.contentAsString)
        verify(chain, times(capacity.toInt())).doFilter(any(), any())
    }

    @Test
    fun `includes Retry-After header on 429 with a positive seconds value`() {
        val request = mockRequest(path = UserController.LOGIN_PATH, ip = "1.2.3.4")
        val chain = mock<FilterChain>()

        repeat(capacity.toInt()) {
            filter.doFilter(request, MockHttpServletResponse(), chain)
        }

        val finalResponse = MockHttpServletResponse()
        filter.doFilter(request, finalResponse, chain)

        val retryAfter = finalResponse.getHeader("Retry-After")?.toLong()
            ?: error("Retry-After header missing")
        assert(retryAfter in (periodSeconds - 1)..periodSeconds) {
            "Retry-After should be ${periodSeconds - 1} or $periodSeconds (just-exhausted bucket), was $retryAfter"
        }
    }

    @Test
    fun `tracks buckets independently per IP`() {
        val ip1 = mockRequest(path = UserController.LOGIN_PATH, ip = "1.1.1.1")
        val ip2 = mockRequest(path = UserController.LOGIN_PATH, ip = "2.2.2.2")
        val chain = mock<FilterChain>()

        repeat(capacity.toInt()) {
            filter.doFilter(ip1, MockHttpServletResponse(), chain)
        }

        val ip2Response = MockHttpServletResponse()
        filter.doFilter(ip2, ip2Response, chain)

        assertEquals(HttpStatus.OK.value(), ip2Response.status)
        verify(chain, times(capacity.toInt() + 1)).doFilter(any(), any())
    }

    @Test
    fun `shares one bucket across login and register paths per IP`() {
        val ip = "1.2.3.4"
        val loginRequest = mockRequest(path = UserController.LOGIN_PATH, ip = ip)
        val registerRequest = mockRequest(path = UserController.REGISTER_PATH, ip = ip)
        val chain = mock<FilterChain>()

        repeat(capacity.toInt()) {
            filter.doFilter(loginRequest, MockHttpServletResponse(), chain)
        }

        val finalResponse = MockHttpServletResponse()
        filter.doFilter(registerRequest, finalResponse, chain)

        assertEquals(HttpStatus.TOO_MANY_REQUESTS.value(), finalResponse.status)
        verify(chain, never()).doFilter(eq<jakarta.servlet.ServletRequest>(registerRequest), any())
    }

    @Test
    fun `rate limits the Google OAuth exchange path against the same per-IP bucket`() {
        val ip = "1.2.3.4"
        val loginRequest = mockRequest(path = UserController.LOGIN_PATH, ip = ip)
        val exchangeRequest = mockRequest(path = UserController.OAUTH_GOOGLE_EXCHANGE_PATH, ip = ip)
        val chain = mock<FilterChain>()

        repeat(capacity.toInt()) {
            filter.doFilter(loginRequest, MockHttpServletResponse(), chain)
        }

        val finalResponse = MockHttpServletResponse()
        filter.doFilter(exchangeRequest, finalResponse, chain)

        assertEquals(HttpStatus.TOO_MANY_REQUESTS.value(), finalResponse.status)
        verify(chain, never()).doFilter(eq<jakarta.servlet.ServletRequest>(exchangeRequest), any())
    }

    private fun mockRequest(
        path: String,
        ip: String,
        method: String = "POST",
    ): HttpServletRequest {
        val request = mock<HttpServletRequest>()
        whenever(request.servletPath).thenReturn(path)
        whenever(request.remoteAddr).thenReturn(ip)
        whenever(request.method).thenReturn(method)
        return request
    }
}
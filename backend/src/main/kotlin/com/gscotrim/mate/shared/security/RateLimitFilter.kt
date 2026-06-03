package com.gscotrim.mate.shared.security

import com.gscotrim.mate.user.controller.UserController
import io.github.bucket4j.Bandwidth
import io.github.bucket4j.Bucket
import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.HttpMethod
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter
import java.time.Duration
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

@Component
class RateLimitFilter(
    @param:Value("\${app.rate-limit.auth-capacity:10}")
    private val capacity: Long,
    @param:Value("\${app.rate-limit.auth-period-seconds:60}")
    private val periodSeconds: Long,
) : OncePerRequestFilter() {

    companion object {
        private const val RETRY_AFTER_HEADER = "Retry-After"
        private val RATE_LIMITED_PATHS = setOf(
            UserController.LOGIN_PATH,
            UserController.REGISTER_PATH,
            UserController.OAUTH_GOOGLE_EXCHANGE_PATH,
        )
    }

    private val log = LoggerFactory.getLogger(RateLimitFilter::class.java)
    private val buckets = ConcurrentHashMap<String, Bucket>()

    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        chain: FilterChain
    ) {
        if (request.method !=  HttpMethod.POST.name() || request.servletPath !in RATE_LIMITED_PATHS) {
            chain.doFilter(request, response)
            return
        }

        val clientIp = request.remoteAddr
        val bucket = buckets.computeIfAbsent(clientIp) { newBucket() }

        val probe = bucket.tryConsumeAndReturnRemaining(1)
        if (probe.isConsumed) {
            chain.doFilter(request, response)
        } else {
            val secondsToWait = TimeUnit.NANOSECONDS.toSeconds(probe.nanosToWaitForRefill).coerceAtLeast(1)
            response.setHeader(RETRY_AFTER_HEADER, secondsToWait.toString())
            log.info("Rate limit exceeded, ip={}, path={}", clientIp, request.servletPath)
            respondWith429(response)
        }
    }

    private fun newBucket(): Bucket =
        Bucket.builder()
            .addLimit(
                Bandwidth.builder()
                    .capacity(capacity)
                    .refillIntervally(capacity, Duration.ofSeconds(periodSeconds))
                    .build()
            )
            .build()

    private fun respondWith429(response: HttpServletResponse) {
        response.status = HttpStatus.TOO_MANY_REQUESTS.value()
        response.contentType = MediaType.APPLICATION_JSON_VALUE
        response.writer.write("""{"message":"Too many requests"}""")
    }
}
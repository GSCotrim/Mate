package com.gscotrim.mate.shared.config

import com.fasterxml.jackson.databind.ObjectMapper
import com.gscotrim.mate.lesson.controller.MediaController
import com.gscotrim.mate.shared.exceptions.ErrorResponse
import com.gscotrim.mate.shared.security.JwtAuthFilter
import com.gscotrim.mate.shared.security.MediaOperatorAuthorizationManager
import jakarta.servlet.http.HttpServletResponse
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.core.Ordered
import org.springframework.core.annotation.Order
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter

@Configuration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
class MediaUploadSecurityConfig {

    companion object {
        const val MEDIA_UPLOAD_CHAIN_ORDER = Ordered.HIGHEST_PRECEDENCE + 20
        const val AUTHENTICATION_REQUIRED_MESSAGE = "Authentication required."
        const val OPERATOR_ONLY_MESSAGE = "Media upload is restricted to the operator."
        private const val OPERATOR_SECRET_PROPERTY = "\${app.media.operator-secret:}"
        private const val MEDIA_ENABLED_PROPERTY = "\${app.media.enabled:false}"
        private const val UPLOAD_CLOSED_WARNING =
            "Media upload is closed: MEDIA_OPERATOR_SECRET is missing or shorter than {} characters"
    }

    private val log = LoggerFactory.getLogger(MediaUploadSecurityConfig::class.java)

    @Bean
    fun mediaOperatorAuthorizationManager(
        @Value(OPERATOR_SECRET_PROPERTY)
        operatorSecret: String,
        @Value(MEDIA_ENABLED_PROPERTY)
        mediaEnabled: Boolean
    ): MediaOperatorAuthorizationManager {
        val manager = MediaOperatorAuthorizationManager(operatorSecret)
        if (mediaEnabled && !manager.hasUsableSecret) {
            log.warn(UPLOAD_CLOSED_WARNING, MediaOperatorAuthorizationManager.MINIMUM_SECRET_LENGTH)
        }
        return manager
    }

    @Bean
    @Order(MEDIA_UPLOAD_CHAIN_ORDER)
    fun mediaUploadChain(
        http: HttpSecurity,
        jwtAuthFilter: JwtAuthFilter,
        mediaOperatorAuthorizationManager: MediaOperatorAuthorizationManager,
        objectMapper: ObjectMapper
    ): SecurityFilterChain = http
        .securityMatcher(MediaController.ALL_PATHS_PATTERN)
        .csrf { it.disable() }
        .sessionManagement { it.sessionCreationPolicy(SessionCreationPolicy.STATELESS) }
        .authorizeHttpRequests { it.anyRequest().access(mediaOperatorAuthorizationManager) }
        .exceptionHandling {
            it.authenticationEntryPoint { _, response, _ ->
                writeRefusal(response, HttpStatus.UNAUTHORIZED, AUTHENTICATION_REQUIRED_MESSAGE, objectMapper)
            }
            it.accessDeniedHandler { _, response, _ ->
                writeRefusal(response, HttpStatus.FORBIDDEN, OPERATOR_ONLY_MESSAGE, objectMapper)
            }
        }
        .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter::class.java)
        .build()

    private fun writeRefusal(
        response: HttpServletResponse,
        status: HttpStatus,
        message: String,
        objectMapper: ObjectMapper
    ) {
        response.status = status.value()
        response.contentType = MediaType.APPLICATION_JSON_VALUE
        objectMapper.writeValue(response.outputStream, ErrorResponse(message))
    }
}

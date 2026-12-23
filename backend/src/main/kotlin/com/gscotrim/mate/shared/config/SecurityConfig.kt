package com.gscotrim.mate.shared.config

import com.gscotrim.mate.lesson.controller.MediaController
import com.gscotrim.mate.shared.health.HealthController
import com.gscotrim.mate.shared.security.JwtAuthFilter
import com.gscotrim.mate.shared.security.RateLimitFilter
import com.gscotrim.mate.user.controller.UserController
import jakarta.servlet.http.HttpServletResponse
import org.springframework.boot.web.servlet.FilterRegistrationBean
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter

@Configuration
@EnableWebSecurity
class SecurityConfig(
    private val jwtAuthFilter: JwtAuthFilter,
    private val rateLimitFilter: RateLimitFilter
) {
    companion object {
        const val OPENAPI_DOCS_BASE_PATH = "/v3/api-docs/**"
        const val SWAGGER_UI_BASE_PATH = "/swagger-ui/**"
        const val SWAGGER_UI_HTML_PATH = "/swagger-ui.html"
    }

    @Bean
    fun filterChain(http: HttpSecurity): SecurityFilterChain = http
        .csrf { it.disable() }
        .sessionManagement { it.sessionCreationPolicy(SessionCreationPolicy.STATELESS) }
        .authorizeHttpRequests {
            it.requestMatchers(UserController.LOGIN_PATH).permitAll()
            it.requestMatchers(UserController.REGISTER_PATH).permitAll()
            it.requestMatchers(UserController.REFRESH_PATH).permitAll()
            it.requestMatchers(UserController.LOGOUT_PATH).permitAll()
            it.requestMatchers(UserController.OAUTH_GOOGLE_PATH).permitAll()
            it.requestMatchers(OPENAPI_DOCS_BASE_PATH, SWAGGER_UI_BASE_PATH, SWAGGER_UI_HTML_PATH).permitAll()
            it.requestMatchers(HealthController.HEALTH_PATH).permitAll()
            it.requestMatchers(MediaController.ALL_PATHS_PATTERN).denyAll()
            it.anyRequest().authenticated()
        }
        .exceptionHandling {
            it.authenticationEntryPoint { _, response, _ ->
                response.sendError(HttpServletResponse.SC_UNAUTHORIZED)
            }
        }
        .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter::class.java)
        .addFilterBefore(rateLimitFilter, JwtAuthFilter::class.java)
        .build()

    @Bean
    fun jwtAuthFilterRegistration(filter: JwtAuthFilter): FilterRegistrationBean<JwtAuthFilter> {
        return FilterRegistrationBean(filter).apply { isEnabled = false }
    }

    @Bean
    fun rateLimitFilterRegistration(filter: RateLimitFilter): FilterRegistrationBean<RateLimitFilter> {
        return FilterRegistrationBean(filter).apply { isEnabled = false }
    }
}

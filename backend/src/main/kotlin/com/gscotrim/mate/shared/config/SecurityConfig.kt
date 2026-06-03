package com.gscotrim.mate.shared.config

import com.gscotrim.mate.shared.security.JwtAuthFilter
import com.gscotrim.mate.shared.security.OAuth2LoginFailureHandler
import com.gscotrim.mate.shared.security.OAuth2LoginSuccessHandler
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
    private val rateLimitFilter: RateLimitFilter,
    private val oAuth2LoginSuccessHandler: OAuth2LoginSuccessHandler,
    private val oAuth2LoginFailureHandler: OAuth2LoginFailureHandler,
) {
    companion object {
        const val OAUTH2_AUTHORIZATION_BASE_PATH = "/oauth2/**"
        const val OAUTH2_REDIRECT_BASE_PATH = "/login/oauth2/**"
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
            it.requestMatchers(UserController.OAUTH_GOOGLE_EXCHANGE_PATH).permitAll()
            it.requestMatchers(OAUTH2_AUTHORIZATION_BASE_PATH, OAUTH2_REDIRECT_BASE_PATH).permitAll()
            it.requestMatchers(OPENAPI_DOCS_BASE_PATH, SWAGGER_UI_BASE_PATH, SWAGGER_UI_HTML_PATH).permitAll()
            it.anyRequest().authenticated()
        }
        .oauth2Login {
            it.successHandler(oAuth2LoginSuccessHandler)
            it.failureHandler(oAuth2LoginFailureHandler)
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

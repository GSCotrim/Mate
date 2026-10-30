package com.gscotrim.mate.shared.config

import com.gscotrim.mate.content.controller.ContentIngestController
import com.gscotrim.mate.shared.security.IngestTokenFilter
import jakarta.servlet.http.HttpServletResponse
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.boot.web.servlet.FilterRegistrationBean
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.core.Ordered
import org.springframework.core.annotation.Order
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter

@Configuration
@EnableConfigurationProperties(ContentIngestProperties::class)
class ContentIngestSecurityConfig {

    @Bean
    fun ingestTokenFilter(properties: ContentIngestProperties): IngestTokenFilter =
        IngestTokenFilter(properties)

    @Bean
    @Order(INGEST_CHAIN_ORDER)
    fun contentIngestChain(http: HttpSecurity, ingestTokenFilter: IngestTokenFilter): SecurityFilterChain = http
        .securityMatcher(ContentIngestController.INGEST_PATH)
        .csrf { it.disable() }
        .sessionManagement { it.sessionCreationPolicy(SessionCreationPolicy.STATELESS) }
        .authorizeHttpRequests { it.anyRequest().authenticated() }
        .exceptionHandling {
            it.authenticationEntryPoint { _, response, _ ->
                response.sendError(HttpServletResponse.SC_UNAUTHORIZED)
            }
        }
        .addFilterBefore(ingestTokenFilter, UsernamePasswordAuthenticationFilter::class.java)
        .build()

    @Bean
    fun ingestTokenFilterRegistration(ingestTokenFilter: IngestTokenFilter): FilterRegistrationBean<IngestTokenFilter> =
        FilterRegistrationBean(ingestTokenFilter).apply { isEnabled = false }

    companion object {
        private const val INGEST_CHAIN_ORDER = Ordered.HIGHEST_PRECEDENCE + 10
    }
}

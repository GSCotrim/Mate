package com.gscotrim.mate.shared.config

import org.springframework.beans.factory.ObjectProvider
import org.springframework.boot.web.client.RestClientCustomizer
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.client.JdkClientHttpRequestFactory
import org.springframework.web.client.RestClient
import java.net.http.HttpClient
import java.time.Clock
import java.time.Duration

@Configuration
class HttpClientConfig {

    companion object {
        private val OUTBOUND_CONNECT_TIMEOUT: Duration = Duration.ofSeconds(3)
        private val OUTBOUND_READ_TIMEOUT: Duration = Duration.ofSeconds(5)
    }

    @Bean
    fun googleRestClientBuilder(
        restClientCustomizers: ObjectProvider<RestClientCustomizer>,
    ): RestClient.Builder {
        val httpClient = HttpClient.newBuilder()
            .connectTimeout(OUTBOUND_CONNECT_TIMEOUT)
            .build()
        val factory = JdkClientHttpRequestFactory(httpClient).apply {
            setReadTimeout(OUTBOUND_READ_TIMEOUT)
        }
        val builder = RestClient.builder().requestFactory(factory)
        restClientCustomizers.orderedStream().forEach { it.customize(builder) }
        return builder
    }

    @Bean
    fun clock(): Clock = Clock.systemUTC()
}

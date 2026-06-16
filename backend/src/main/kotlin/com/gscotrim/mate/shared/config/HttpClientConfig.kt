package com.gscotrim.mate.shared.config

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.time.Clock

@Configuration
class HttpClientConfig {

    @Bean
    fun clock(): Clock = Clock.systemUTC()
}

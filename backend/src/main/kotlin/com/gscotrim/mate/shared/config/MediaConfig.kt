package com.gscotrim.mate.shared.config

import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Configuration

@Configuration
@EnableConfigurationProperties(MediaProperties::class)
class MediaConfig

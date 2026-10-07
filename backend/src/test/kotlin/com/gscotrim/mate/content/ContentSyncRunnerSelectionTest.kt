package com.gscotrim.mate.content

import com.gscotrim.mate.content.business.ContentSyncService
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.mockito.kotlin.mock
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer
import org.springframework.boot.test.context.runner.ApplicationContextRunner
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

class ContentSyncRunnerSelectionTest {

    private val contextRunner = ApplicationContextRunner()
        .withUserConfiguration(
            ContentSyncServiceStubConfiguration::class.java,
            ContentSyncRunner::class.java
        )

    @Test
    fun `enabled flag creates ContentSyncRunner`() {
        contextRunner
            .withPropertyValues("app.content.sync-on-startup=true")
            .run { context ->
                assertThat(context).hasSingleBean(ContentSyncRunner::class.java)
            }
    }

    @Test
    fun `disabled flag omits ContentSyncRunner`() {
        contextRunner
            .withPropertyValues("app.content.sync-on-startup=false")
            .run { context ->
                assertThat(context).doesNotHaveBean(ContentSyncRunner::class.java)
            }
    }

    @Test
    fun `absent flag omits ContentSyncRunner`() {
        contextRunner
            .run { context ->
                assertThat(context).doesNotHaveBean(ContentSyncRunner::class.java)
            }
    }

    @Test
    fun `sync profile creates ContentSyncRunner`() {
        contextRunner
            .withInitializer(ConfigDataApplicationContextInitializer())
            .withPropertyValues("spring.profiles.active=sync")
            .run { context ->
                assertThat(context).hasSingleBean(ContentSyncRunner::class.java)
            }
    }

    @Configuration(proxyBeanMethods = false)
    class ContentSyncServiceStubConfiguration {

        @Bean
        fun contentSyncService(): ContentSyncService = mock()
    }
}

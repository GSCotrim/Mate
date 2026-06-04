package com.gscotrim.mate.content

import com.gscotrim.mate.content.business.ContentSyncService
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.stereotype.Component

@Component
@ConditionalOnProperty("app.content.sync-on-startup", havingValue = "true")
class ContentSyncRunner(private val service: ContentSyncService) : ApplicationRunner {

    override fun run(args: ApplicationArguments) = service.syncAll()
}

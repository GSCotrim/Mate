package com.gscotrim.mate.home.controller

import com.gscotrim.mate.home.business.HomeOverviewService
import com.gscotrim.mate.home.model.dto.HomeOverviewResponse
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/api/v1")
class HomeOverviewController(
    private val homeOverviewService: HomeOverviewService
) {

    companion object {
        const val HOME_OVERVIEW_PATH = "/home/overview"
    }

    @GetMapping(HOME_OVERVIEW_PATH)
    fun getHomeOverview(@AuthenticationPrincipal userId: UUID): HomeOverviewResponse =
        homeOverviewService.getOverview(userId)
}

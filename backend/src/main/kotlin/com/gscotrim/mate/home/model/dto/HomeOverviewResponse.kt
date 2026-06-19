package com.gscotrim.mate.home.model.dto

data class HomeOverviewResponse(
    val subjects: List<SubjectOverviewResponse>,
    val resumeTarget: ResumeTargetResponse?
)

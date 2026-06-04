package com.gscotrim.mate.subject.controller

import com.gscotrim.mate.subject.business.SubjectService
import com.gscotrim.mate.subject.model.dto.SubjectResponse
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController

@RestController
class SubjectController(
    private val subjectService: SubjectService
) {
    companion object {
        const val SUBJECTS_PATH = "/api/v1/subjects"
    }

    @GetMapping(SUBJECTS_PATH)
    fun list(): List<SubjectResponse> =
        subjectService.listSubjects().map { SubjectResponse(it.id, it.name, it.description) }
}

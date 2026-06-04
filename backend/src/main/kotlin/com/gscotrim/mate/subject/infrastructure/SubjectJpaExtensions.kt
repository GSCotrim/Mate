package com.gscotrim.mate.subject.infrastructure

import com.gscotrim.mate.subject.model.Subject

fun SubjectJpa.toSubject() = Subject(id, name, description, orderIndex)

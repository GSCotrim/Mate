package com.gscotrim.mate.content

import com.gscotrim.mate.lesson.infrastructure.ExerciseJpa
import com.gscotrim.mate.lesson.infrastructure.ExerciseOptionJpa
import com.gscotrim.mate.lesson.infrastructure.LessonBlockJpa
import com.gscotrim.mate.lesson.infrastructure.LessonJpa
import com.gscotrim.mate.subject.infrastructure.SubjectJpa
import com.gscotrim.mate.topic.infrastructure.TopicJpa
import com.gscotrim.mate.track.infrastructure.TrackJpa

data class ContentTree(
    val subject: SubjectJpa,
    val topics: List<TopicJpa>,
    val tracks: List<TrackJpa>,
    val lessons: List<LessonJpa>,
    val blocks: List<LessonBlockJpa>,
    val exercises: List<ExerciseJpa>,
    val options: List<ExerciseOptionJpa>
)

package com.gscotrim.mate.topic.infrastructure

import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface TopicJpaRepository : JpaRepository<TopicJpa, UUID>

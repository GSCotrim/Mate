package com.gscotrim.mate.lesson.infrastructure

import com.gscotrim.mate.shared.exceptions.MediaDisabledException
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class NoOpStoragePortTest {

    private val storagePort = NoOpStoragePort()

    @Test
    fun `presignPut throws MediaDisabledException`() {
        assertThrows<MediaDisabledException> { storagePort.presignPut("media/key.svg", "image/svg+xml") }
    }

    @Test
    fun `presignGet throws MediaDisabledException`() {
        assertThrows<MediaDisabledException> { storagePort.presignGet("media/key.svg") }
    }

    @Test
    fun `exists throws MediaDisabledException`() {
        assertThrows<MediaDisabledException> { storagePort.exists("media/key.svg") }
    }

    @Test
    fun `head throws MediaDisabledException`() {
        assertThrows<MediaDisabledException> { storagePort.head("media/key.svg") }
    }
}

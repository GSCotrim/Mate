package com.gscotrim.mate.content

import java.nio.file.Path

object ContentPaths {

    fun resolveWithin(base: Path, relative: String): Path {
        val normalizedBase = base.normalize()
        val target = normalizedBase.resolve(relative).normalize()
        if (!target.startsWith(normalizedBase)) {
            throw ContentValidationException("markdownFile '$relative' escapes the content directory")
        }
        return target
    }
}

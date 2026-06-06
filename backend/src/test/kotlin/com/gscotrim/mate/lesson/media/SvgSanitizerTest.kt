package com.gscotrim.mate.lesson.media

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class SvgSanitizerTest {

    private val sanitizer = SvgSanitizer()

    @Test
    fun `strips script elements`() {
        val svg = """<svg><script>alert('x')</script><rect width="10" height="10"/></svg>"""

        val sanitized = sanitizer.sanitize(svg)

        assertThat(sanitized).doesNotContain("script")
        assertThat(sanitized).doesNotContain("alert")
        assertThat(sanitized).contains("<rect")
    }

    @Test
    fun `strips self-closing script elements`() {
        val svg = """<svg><script src="evil.js"/><rect/></svg>"""

        val sanitized = sanitizer.sanitize(svg)

        assertThat(sanitized).doesNotContain("script")
        assertThat(sanitized).contains("<rect")
    }

    @Test
    fun `strips on event handler attributes`() {
        val svg = """<svg><rect onclick="steal()" onmouseover='go()' width="10"/></svg>"""

        val sanitized = sanitizer.sanitize(svg)

        assertThat(sanitized).doesNotContain("onclick")
        assertThat(sanitized).doesNotContain("onmouseover")
        assertThat(sanitized).contains("""width="10"""")
    }

    @Test
    fun `strips foreignObject elements`() {
        val svg = """<svg><foreignObject><body>html</body></foreignObject><circle/></svg>"""

        val sanitized = sanitizer.sanitize(svg)

        assertThat(sanitized).doesNotContain("foreignObject")
        assertThat(sanitized).contains("<circle")
    }

    @Test
    fun `neutralizes external use references`() {
        val svg = """<svg><use href="http://evil.com/x.svg#a"/></svg>"""

        val sanitized = sanitizer.sanitize(svg)

        assertThat(sanitized).doesNotContain("evil.com")
    }

    @Test
    fun `neutralizes external xlink href references`() {
        val svg = """<svg><use xlink:href="https://evil.com/x.svg"/></svg>"""

        val sanitized = sanitizer.sanitize(svg)

        assertThat(sanitized).doesNotContain("evil.com")
    }

    @Test
    fun `neutralizes single-quoted external references`() {
        val svg = """<svg><use href='http://evil.com/x.svg'/></svg>"""

        val sanitized = sanitizer.sanitize(svg)

        assertThat(sanitized).doesNotContain("evil.com")
    }

    @Test
    fun `neutralizes unquoted external references`() {
        val svg = """<svg><use href=http://evil.com/x.svg /></svg>"""

        val sanitized = sanitizer.sanitize(svg)

        assertThat(sanitized).doesNotContain("evil.com")
    }

    @Test
    fun `strips unquoted on event handler attributes`() {
        val svg = """<svg><rect onclick=steal() width="10"/></svg>"""

        val sanitized = sanitizer.sanitize(svg)

        assertThat(sanitized).doesNotContain("onclick")
        assertThat(sanitized).doesNotContain("steal")
    }

    @Test
    fun `preserves local fragment use references`() {
        val svg = """<svg><defs><g id="shape"><rect/></g></defs><use href="#shape"/></svg>"""

        val sanitized = sanitizer.sanitize(svg)

        assertThat(sanitized).contains("""href="#shape"""")
    }

    @Test
    fun `leaves benign vector markup intact`() {
        val svg = """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100"><path d="M10 10 L90 90" stroke="black"/></svg>"""

        val sanitized = sanitizer.sanitize(svg)

        assertThat(sanitized).isEqualTo(svg)
    }
}

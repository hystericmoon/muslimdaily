package id.haho.muslimdaily.feature.salat

import org.junit.Test
import kotlin.test.assertEquals

class SalatToolsTest {
    @Test
    fun `at the very top the grid is full size`() = assertEquals(0f, collapseProgress(0, 0, 200f))

    @Test
    fun `progress follows the scroll offset`() = assertEquals(0.5f, collapseProgress(0, 100, 200f))

    @Test
    fun `progress stops at one`() = assertEquals(1f, collapseProgress(0, 500, 200f))

    @Test
    fun `scrolled past the first item is fully collapsed`() = assertEquals(1f, collapseProgress(3, 0, 200f))

    @Test
    fun `an unmeasured grid stays expanded`() = assertEquals(0f, collapseProgress(0, 40, 0f))
}

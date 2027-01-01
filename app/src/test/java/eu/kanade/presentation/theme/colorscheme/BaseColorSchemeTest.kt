package eu.kanade.presentation.theme.colorscheme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

/**
 * SY-specific file
 */
class BaseColorSchemeTest {

    private fun colorScheme(
        isDark: Boolean = true,
        isAmoled: Boolean = true,
        overrideDarkSurfaceContainers: Boolean = true,
        isTotalBlack: Boolean = true,
    ) = TachiyomiColorScheme.getColorScheme(isDark, isAmoled, overrideDarkSurfaceContainers, isTotalBlack)

    private fun ColorScheme.surfaceContainers() = listOf(
        surfaceVariant,
        surfaceContainerLowest,
        surfaceContainerLow,
        surfaceContainer,
        surfaceContainerHigh,
        surfaceContainerHighest,
    )

    @Test
    fun `total black turns every surface container black`() {
        colorScheme().surfaceContainers().toSet() shouldBe setOf(Color.Black)
    }

    @Test
    fun `total black also applies to themes keeping their own surface containers`() {
        colorScheme(overrideDarkSurfaceContainers = false).surfaceContainers().toSet() shouldBe setOf(Color.Black)
    }

    @Test
    fun `total black needs the pure black dark mode`() {
        colorScheme(isAmoled = false) shouldBe TachiyomiColorScheme.darkScheme
        colorScheme(isDark = false) shouldBe TachiyomiColorScheme.lightScheme
    }

    @Test
    fun `surface containers stay dark grey without total black`() {
        colorScheme(isTotalBlack = false).surfaceContainer shouldBe Color(0xFF0C0C0C)
    }
}

package com.mentalmath.app.ui.shadow

import com.mentalmath.app.domain.TiltShadowDelta
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class TiltShadowDeferredReadTest {
    @Test
    fun holderIdentityStaysStableWhenSensorValuesChange() {
        val state = TiltShadowState()
        val first = state
        state.publish(TiltShadowDelta(1.2f, -0.4f))
        assertSame(first, state)
        assertEquals(1.2f, state.delta.value.dxDp, 0.0001f)
        assertEquals(-0.4f, state.delta.value.dyDp, 0.0001f)
        state.publish(TiltShadowDelta(1.2f, -0.4f))
        assertEquals(1.2f, state.delta.value.dxDp, 0.0001f)
    }

    @Test
    fun compositionLocalHoldsAStableStateHolder() {
        val theme = readMain("ui/theme/Theme.kt")
        assertTrue(theme.contains("staticCompositionLocalOf"))
        assertTrue(theme.contains("TiltShadowState"))
        assertFalse(
            "LocalTiltShadowDelta must not publish a raw TiltShadowDelta that changes every sensor tick",
            theme.contains("compositionLocalOf { TiltShadowDelta() }"),
        )
    }

    @Test
    fun rootProvidesTheHolderWithoutReadingSensorValuesDuringComposition() {
        val root = readMain("ui/MentalMathRoot.kt")
        assertTrue(root.contains("rememberTiltShadowState()"))
        assertTrue(root.contains("LocalTiltShadowDelta provides tiltShadow"))
        assertFalse(root.contains("tiltShadow.delta"))
        assertFalse(root.contains("rememberTiltShadowDelta()"))
    }

    @Test
    fun shadowConsumersReadDeltaOnlyInDrawOrLayerLambdas() {
        val consumers = listOf(
            "ui/components/PaperCard.kt",
            "ui/components/Numpad.kt",
            "ui/components/BackArrowButton.kt",
        )
        consumers.forEach { relative ->
            val source = readMain(relative)
            assertTrue("$relative should obtain the stable holder", source.contains("LocalTiltShadowDelta.current"))
            assertFalse(
                "$relative must not snapshot tilt during composition",
                source.contains("val tilt = LocalTiltShadowDelta.current"),
            )
            val compositionReads = Regex("""tiltShadow\.delta\.value""").findAll(source).toList()
            assertTrue("$relative should read the deferred delta", compositionReads.isNotEmpty())
            compositionReads.forEach { match ->
                val prefix = source.substring(0, match.range.first)
                val inGraphicsLayer = prefix.lastIndexOf("graphicsLayer") > prefix.lastIndexOf("@Composable")
                val inCanvas = prefix.lastIndexOf("Canvas") > prefix.lastIndexOf("@Composable")
                assertTrue(
                    "$relative reads tiltShadow.delta.value outside a draw/layer lambda",
                    inGraphicsLayer || inCanvas,
                )
            }
            assertFalse("$relative still uses composition-time Modifier.offset with tilt", source.contains("offset(x = shadowX") || source.contains("offset(shadowX"))
        }
    }

    private fun readMain(relative: String): String {
        val candidates = listOf(
            File("src/main/java/com/mentalmath/app/$relative"),
            File("app/src/main/java/com/mentalmath/app/$relative"),
        )
        val file = candidates.firstOrNull { it.exists() }
            ?: error("Missing source file $relative from ${File(".").absolutePath}")
        return file.readText()
    }
}

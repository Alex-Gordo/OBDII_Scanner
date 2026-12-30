package dev.is300h.obd.ui

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import org.junit.Test
import org.robolectric.annotation.Config

/** With the tabs and the phone's own bars taken off, a full screen must still have room for the driving info. */
class WholeAppInfoTest : WholeAppTest() {
    private val info = SemanticsMatcher("shows the driving info") { node ->
        node.config.getOrElse(SemanticsProperties.ContentDescription) { emptyList() }.any { "This trip:" in it }
    }

    @Test
    @Config(qualifiers = "w360dp-h592dp")
    fun aSmallPhoneShowsTheDrivingInfo() {
        compose.onNode(info).assertExists()
    }

    @Test
    fun aLargePhoneShowsTheDrivingInfo() {
        compose.onNode(info).assertExists()
    }
}

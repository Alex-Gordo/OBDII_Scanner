package dev.is300h.obd.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.text.TextLayoutResult
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue

internal fun ComposeTestRule.controls(): List<SemanticsNode> = onAllNodes(hasClickAction()).fetchSemanticsNodes()

/** Every control says what it is and is at least 48 dp in both directions, Android's own minimum. */
internal fun ComposeTestRule.checkTargets(where: String) {
    val min = 48f * density.density - 1f
    controls().forEach { node ->
        val name = node.config.getOrNull(SemanticsProperties.Text).orEmpty().joinToString(" ")
        assertTrue("a control in $where has no name", name.isNotBlank())
        assertTrue("$name in $where is ${node.size}", node.size.height >= min && node.size.width >= min)
    }
}

/** No text is cut off. */
internal fun ComposeTestRule.checkText(where: String) {
    val texts = SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult)
    onAllNodes(texts, useUnmergedTree = true).fetchSemanticsNodes().forEach { node ->
        val results = mutableListOf<TextLayoutResult>()
        node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
        results.forEach {
            val wide = it.lineCount == 1 && it.multiParagraph.maxIntrinsicWidth > it.size.width + 1
            assertFalse("cut off in $where: ${it.layoutInput.text}", wide || it.didOverflowHeight)
        }
    }
}

/** Controls keep off each other, off [lamps], and off the round [dial]. */
internal fun ComposeTestRule.checkNoOverlap(lamps: Rect, dial: Rect) {
    val boxes = controls().map { it.boundsInRoot }
    for (box in boxes) {
        val nearest = Offset(dial.center.x.coerceIn(box.left, box.right), dial.center.y.coerceIn(box.top, box.bottom))
        assertTrue("$box covers the dial", (nearest - dial.center).getDistance() >= dial.width / 2f)
        assertFalse("$box covers the lamps", box.overlaps(lamps))
        assertTrue("$box covers another control", boxes.count { it.overlaps(box) } == 1)
    }
}

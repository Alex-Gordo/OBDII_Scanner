package dev.is300h.obd.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.is300h.obd.lfa.ClusterPose
import dev.is300h.obd.lfa.ClusterReading
import dev.is300h.obd.lfa.LfaCluster

private val STATUS_BAR = 36.dp
private val NAV_BAR = 48.dp

/** The cluster between a phone's own bars, as edge-to-edge insets leave it. */
@Composable
internal fun PhoneWithSystemBars(reading: ClusterReading, pose: ClusterPose) {
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        LfaCluster(
            reading,
            pose,
            modifier = Modifier.fillMaxSize().padding(top = STATUS_BAR, bottom = NAV_BAR),
        )
        Box(
            Modifier.fillMaxWidth().height(STATUS_BAR).background(Color(0xFF12161C)),
            contentAlignment = Alignment.CenterStart,
        ) {
            Text("19:52", color = Color(0xFFE6EBEF), fontSize = 13.sp, modifier = Modifier.padding(start = 18.dp))
        }
        Box(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(NAV_BAR).background(Color(0xFF12161C)),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceEvenly,
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(14.dp).background(Color(0xFFD5DCE3), RoundedCornerShape(2.dp)))
                Box(Modifier.size(16.dp).background(Color(0xFFD5DCE3), CircleShape))
                Box(Modifier.size(width = 18.dp, height = 12.dp).background(Color(0xFFD5DCE3), RoundedCornerShape(2.dp)))
            }
        }
    }
}

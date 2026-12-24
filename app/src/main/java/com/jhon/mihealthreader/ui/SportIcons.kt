package com.jhon.mihealthreader.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DirectionsBike
import androidx.compose.material.icons.outlined.DirectionsRun
import androidx.compose.material.icons.outlined.DirectionsWalk
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Pool
import androidx.compose.material.icons.outlined.SportsGymnastics
import androidx.compose.material.icons.outlined.SportsTennis
import androidx.compose.material.icons.outlined.Terrain
import androidx.compose.ui.graphics.vector.ImageVector

object SportIcons {
    fun of(type: String): ImageVector = when {
        type.contains("running") -> Icons.Outlined.DirectionsRun
        type.contains("riding") || type.contains("cycling") -> Icons.Outlined.DirectionsBike
        type.contains("walking") -> Icons.Outlined.DirectionsWalk
        type.contains("strength") || type.contains("training") -> Icons.Outlined.FitnessCenter
        type.contains("swimming") -> Icons.Outlined.Pool
        type.contains("climbing") -> Icons.Outlined.Terrain
        type.contains("rope") || type.contains("skipping") -> Icons.Outlined.SportsGymnastics
        type.contains("pingpong") || type.contains("badminton") -> Icons.Outlined.SportsTennis
        else -> Icons.Outlined.DirectionsRun
    }
}

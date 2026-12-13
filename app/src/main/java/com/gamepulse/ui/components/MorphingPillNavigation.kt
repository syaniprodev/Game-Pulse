package com.gamepulse.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gamepulse.ui.AppTab
import com.gamepulse.ui.util.motionSpec
import com.gamepulse.ui.util.rememberReducedMotion

/**
 * Floating morphing pill: inactive destinations are icon-only, the active one expands
 * to show its label. Widths adapt to the available screen width so the pill fits narrow
 * phones; the label ellipsizes at large font scales while TalkBack still gets the full
 * tab name from the content description.
 */
@Composable
fun MorphingPillNavigation(
    selected: AppTab,
    darkTheme: Boolean,
    modifier: Modifier = Modifier,
    onSelect: (AppTab) -> Unit
) {
    val reducedMotion = rememberReducedMotion()
    val fill = if (darkTheme) Color(0xE619263B) else Color(0xEAFBFCFF)
    val border = if (darkTheme) Color.White.copy(alpha = 0.16f) else Color(0xFFB8C5D9)
    Surface(
        modifier = modifier.shadow(22.dp, CircleShape),
        color = fill,
        shape = CircleShape,
        border = BorderStroke(1.dp, border)
    ) {
        BoxWithConstraints {
            val outerPadding = 5.dp
            val itemGap = 2.dp
            val inactiveWidth = 44.dp
            val gaps = itemGap * (AppTab.entries.size - 1)
            val activeWidth = (maxWidth - outerPadding * 2 - gaps - inactiveWidth * (AppTab.entries.size - 1))
                .coerceIn(64.dp, 120.dp)
            Row(
                Modifier
                    .padding(outerPadding)
                    .selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(itemGap),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppTab.entries.forEach { tab ->
                    val active = selected == tab
                    val width by animateDpAsState(
                        targetValue = if (active) activeWidth else inactiveWidth,
                        animationSpec = motionSpec(
                            reducedMotion,
                            spring(dampingRatio = 0.72f, stiffness = 420f)
                        ),
                        label = "nav-width-${tab.name}"
                    )
                    val activeColor = if (darkTheme) Color.White else Color(0xFF16243A)
                    val inactiveColor = if (darkTheme) Color(0xFFB5C2D8) else Color(0xFF5B6880)
                    Row(
                        modifier = Modifier
                            .width(width)
                            .height(48.dp)
                            .clip(CircleShape)
                            .background(
                                if (active) {
                                    Color(0xFF477FD4).copy(alpha = if (darkTheme) 0.36f else 0.17f)
                                } else {
                                    Color.Transparent
                                }
                            )
                            .selectable(selected = active, role = Role.Tab, onClick = { onSelect(tab) })
                            .semantics { contentDescription = tab.label }
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            tab.glyph,
                            modifier = Modifier.clearAndSetSemantics { },
                            color = if (active) activeColor else inactiveColor,
                            fontSize = 19.sp
                        )
                        if (active) {
                            Spacer(Modifier.width(5.dp))
                            Text(
                                tab.label,
                                modifier = Modifier.clearAndSetSemantics { },
                                color = activeColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

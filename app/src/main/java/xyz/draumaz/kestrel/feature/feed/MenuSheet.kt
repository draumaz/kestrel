@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package xyz.draumaz.kestrel.feature.feed

import xyz.draumaz.kestrel.ui.ExpressiveShapes
import xyz.draumaz.kestrel.ui.ShapeBadge
import xyz.draumaz.kestrel.ui.expressiveContainerPair
import xyz.draumaz.kestrel.ui.keyTapHaptic

import androidx.compose.runtime.remember
import androidx.compose.foundation.interaction.MutableInteractionSource
import xyz.draumaz.kestrel.ui.watchPress
import xyz.draumaz.kestrel.ui.pressMorphCorner
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/*
 * The menus that slide up from the bottom (#181), as Material 3 Expressive's: rows in
 * rounded groups, 2dp apart and inset from the sheet's edges (as Settings' and History's),
 * an icon on each, and the picked one a fully round pill in the side bar's selected colour.
 * One look for every menu: Top's time range, Profile's sort, accounts, a post's ⋯, and
 * Settings' pickers.
 */

/** One row of a [MenuGroup]. [selected] rows are choices (radio buttons, to screen readers). */
class MenuEntry(
    val title: String,
    val icon: ImageVector? = null,
    val subtitle: String? = null,
    val selected: Boolean? = null,
    val danger: Boolean = false,
    val leading: (@Composable () -> Unit)? = null,
    val trailing: (@Composable () -> Unit)? = null,
    /** Drawn in place of the title's text (a flair chip, #405); [title] is still its name. */
    val titleContent: (@Composable () -> Unit)? = null,
    val onClick: (() -> Unit)? = null,
)

class MenuGroupScope internal constructor() {
    internal val entries = mutableListOf<MenuEntry>()

    fun item(
        title: String,
        icon: ImageVector? = null,
        subtitle: String? = null,
        selected: Boolean? = null,
        danger: Boolean = false,
        leading: (@Composable () -> Unit)? = null,
        trailing: (@Composable () -> Unit)? = null,
        // Before onClick: `item("…") { … }`'s block must stay the tap, not a title (#414).
        titleContent: (@Composable () -> Unit)? = null,
        onClick: (() -> Unit)? = null,
    ) {
        entries += MenuEntry(title, icon, subtitle, selected, danger, leading, trailing, titleContent, onClick)
    }
}

/** A menu section's name, over its group. */
@Composable
fun MenuLabel(text: String) {
    Text(
        text,
        Modifier.padding(start = 22.dp, top = 6.dp, end = 22.dp, bottom = 8.dp),
        style = MaterialTheme.typography.labelLargeEmphasized,
        color = MaterialTheme.colorScheme.primary,
    )
}

/** A group of menu rows; its outer corners are round only where it starts and ends. */
@Composable
fun MenuGroup(build: MenuGroupScope.() -> Unit) {
    val entries = MenuGroupScope().apply(build).entries
    if (entries.isEmpty()) return
    Column(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        entries.forEachIndexed { i, e -> MenuRow(e, first = i == 0, last = i == entries.lastIndex) }
    }
}

@Composable
private fun MenuRow(e: MenuEntry, first: Boolean, last: Boolean) {
    val cs = MaterialTheme.colorScheme
    val on = e.selected == true
    // Connected expressive group corners: 24dp outer, 6dp inner, morphing to 28dp pill when picked.
    val topTo by animateDpAsState(if (on) 28.dp else if (first) 24.dp else 6.dp, label = "menuTop")
    val bottomTo by animateDpAsState(if (on) 28.dp else if (last) 24.dp else 6.dp, label = "menuBottom")
    // Pressed, the inner corners round out like the menu's outer ones (#392).
    val press = remember { MutableInteractionSource() }
    val pressed = pressMorphCorner(press, rest = 6.dp, pressed = 20.dp)
    val top = maxOf(topTo, pressed)
    val bottom = maxOf(bottomTo, pressed)
    val bg by animateColorAsState(if (on) cs.primaryContainer else cs.surfaceContainer, label = "menuBg")
    val fg = when {
        on -> cs.onPrimaryContainer
        e.danger -> cs.error
        else -> cs.onSurface
    }
    val click = e.onClick
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .watchPress(press)
            .clip(RoundedCornerShape(top, top, bottom, bottom))
            .background(bg)
            .then(
                when {
                    click == null -> Modifier
                    e.selected != null -> Modifier.selectable(selected = on, role = Role.RadioButton, onClick = click)
                    else -> Modifier.clickable(onClick = click).keyTapHaptic()
                },
            )
            .padding(start = 14.dp, top = 10.dp, end = 14.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (e.leading != null) {
            e.leading.invoke()
        } else if (e.icon != null) {
            val (badgeBg, badgeFg) = when {
                on -> cs.primary to cs.onPrimary
                e.danger -> cs.errorContainer to cs.onErrorContainer
                else -> expressiveContainerPair(e.title)
            }
            ShapeBadge(e.icon, ExpressiveShapes.forKey(e.title), size = 38.dp, container = badgeBg, content = badgeFg)
        }
        Column(Modifier.weight(1f)) {
            if (e.titleContent != null) e.titleContent.invoke() else Text(e.title, color = fg, style = MaterialTheme.typography.titleMediumEmphasized)
            if (e.subtitle != null) {
                Text(e.subtitle, color = if (on) fg.copy(alpha = 0.85f) else cs.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
        }
        if (e.trailing != null) e.trailing.invoke() else if (on) Icon(Icons.Rounded.Check, "Selected", tint = fg)
    }
}

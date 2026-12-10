package com.example.bd2modmanager.ui.screens

import com.example.bd2modmanager.i18n.tr
import com.example.bd2modmanager.i18n.trf
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.bd2modmanager.data.model.CostumeEntry
import com.example.bd2modmanager.data.model.ModInfo
import com.example.bd2modmanager.data.model.ResolutionState

private val IdleColor = Color(0xFF1E88E5)
private val CutsceneColor = Color(0xFFF9A825)
private val OtherColor = Color(0xFF8E24AA)

private val GrayscaleFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })

private fun isIdle(mod: ModInfo) = mod.type.equals("idle", ignoreCase = true)
private fun isCutscene(mod: ModInfo) = mod.type.equals("cutscene", ignoreCase = true)

/**
 * Grid of every known costume with its portrait. Costumes that have at least one mod in the
 * mod folder are shown in colour with a badge per mod type (idle / cutscene / other); the rest
 * are greyed out. Tapping a costume that has mods selects or deselects all of its mods.
 */
@Composable
fun CostumeGridScreen(
    costumes: List<CostumeEntry>,
    mods: List<ModInfo>,
    selectedMods: Set<android.net.Uri>,
    portraitUrlFor: (String) -> String?,
    onToggleMods: (List<ModInfo>) -> Unit,
    modifier: Modifier = Modifier
) {
    var onlyWithMods by rememberSaveable { mutableStateOf(false) }

    val modsByCostume = remember(mods) {
        mods.filter { it.resolutionState == ResolutionState.KNOWN }
            .groupBy { it.character to it.costume }
    }
    val idleTotal = remember(modsByCostume) { modsByCostume.values.sumOf { list -> list.count { isIdle(it) } } }
    val cutsceneTotal = remember(modsByCostume) { modsByCostume.values.sumOf { list -> list.count { isCutscene(it) } } }

    val visible = remember(costumes, modsByCostume, onlyWithMods) {
        if (onlyWithMods) costumes.filter { modsByCostume.containsKey(it.character to it.costume) } else costumes
    }
    val grouped = remember(visible) { visible.groupBy { it.character } }

    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = onlyWithMods,
                onClick = { onlyWithMods = !onlyWithMods },
                label = { Text(tr("Only with mods")) }
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = trf("Idle {idle}  -  Cutscene {cutscene}", "idle" to idleTotal, "cutscene" to cutsceneTotal),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (visible.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = if (costumes.isEmpty()) tr("Character list not loaded yet.") else tr("No costumes with mods."),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 96.dp),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)
            ) {
                grouped.forEach { (character, entries) ->
                    item(key = "header_$character", span = { GridItemSpan(maxLineSpan) }) {
                        Column(modifier = Modifier.padding(top = 8.dp)) {
                            Text(
                                text = character,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            HorizontalDivider(modifier = Modifier.padding(top = 4.dp))
                        }
                    }
                    items(items = entries, key = { it.fileId }) { entry ->
                        val cellMods = modsByCostume[entry.character to entry.costume].orEmpty()
                        val isSelected = cellMods.isNotEmpty() && cellMods.all { it.uri in selectedMods }
                        CostumeCell(
                            entry = entry,
                            mods = cellMods,
                            isSelected = isSelected,
                            portraitUrl = portraitUrlFor(entry.fileId),
                            onClick = { onToggleMods(cellMods) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CostumeCell(
    entry: CostumeEntry,
    mods: List<ModInfo>,
    isSelected: Boolean,
    portraitUrl: String?,
    onClick: () -> Unit
) {
    val hasMods = mods.isNotEmpty()
    val idleCount = mods.count { isIdle(it) }
    val cutsceneCount = mods.count { isCutscene(it) }
    val otherCount = mods.size - idleCount - cutsceneCount
    val shape = RoundedCornerShape(10.dp)

    Box(
        modifier = Modifier
            .aspectRatio(0.78f)
            .clip(shape)
            .then(if (isSelected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, shape) else Modifier)
            .clickable(enabled = hasMods, onClick = onClick)
    ) {
        PortraitImage(
            url = portraitUrl,
            description = entry.costume,
            grayscale = !hasMods,
            modifier = Modifier.fillMaxSize()
        )

        Text(
            text = entry.costume,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            fontSize = 11.sp,
            color = Color.White,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.6f))
                .padding(horizontal = 4.dp, vertical = 3.dp)
        )

        if (hasMods) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(4.dp),
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(3.dp)
            ) {
                if (idleCount > 0) TypeBadge(Icons.Default.Person, idleCount, IdleColor)
                if (cutsceneCount > 0) TypeBadge(Icons.Default.Movie, cutsceneCount, CutsceneColor)
                if (otherCount > 0) TypeBadge(Icons.Default.Category, otherCount, OtherColor)
            }
        }

        if (isSelected) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = tr("Selected"),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(20.dp)
                    .background(Color.White, RoundedCornerShape(50))
            )
        }
    }
}

@Composable
private fun TypeBadge(icon: ImageVector, count: Int, color: Color) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(color)
            .padding(horizontal = 4.dp, vertical = 1.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(11.dp))
        Spacer(Modifier.width(2.dp))
        Text(text = count.toString(), color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}

/** Portrait loaded from [url] (cached by Coil). Falls back to a plain placeholder when null. */
@Composable
fun PortraitImage(
    url: String?,
    description: String,
    modifier: Modifier = Modifier,
    grayscale: Boolean = false
) {
    val context = LocalContext.current
    Box(modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant)) {
        if (url != null) {
            AsyncImage(
                model = ImageRequest.Builder(context).data(url).crossfade(true).build(),
                contentDescription = description,
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopCenter,
                colorFilter = if (grayscale) GrayscaleFilter else null,
                alpha = if (grayscale) 0.45f else 1f,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = Icons.Default.Person,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(24.dp)
            )
        }
    }
}

/** Small rounded portrait used in the mod list rows. */
@Composable
fun PortraitThumb(url: String?, description: String, modifier: Modifier = Modifier) {
    PortraitImage(
        url = url,
        description = description,
        modifier = modifier.clip(RoundedCornerShape(8.dp))
    )
}

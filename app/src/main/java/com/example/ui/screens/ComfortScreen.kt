package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.spiritual.ComfortSyncRepository
import com.example.ui.components.StatusPill
import com.example.ui.theme.BrandDeepTeal
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComfortScreen(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sections = listOf("Quranic Verses", "Prophets' Trials", "Healing Duas")
    val pagerState = rememberPagerState(initialPage = 0) { sections.size }
    var syncState by remember { mutableStateOf(ComfortSyncRepository.loadCachedState(context)) }
    val syncFmt = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }

    fun triggerOnlineSync() {
        if (syncState.isSyncing) return
        scope.launch {
            syncState = syncState.copy(isSyncing = true)
            syncState = ComfortSyncRepository.syncOnlineContent(context)
        }
    }

    DisposableEffect(context) {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                scope.launch {
                    if (!syncState.isSyncing) {
                        syncState = syncState.copy(
                            isOnline = true,
                            syncStatusMessage = if (syncState.lastSyncedMillis > 0L) {
                                "Connected • Tap New Insights to update"
                            } else {
                                "Connected • Tap New Insights to fetch online"
                            },
                        )
                    }
                }
            }

            override fun onLost(network: Network) {
                scope.launch {
                    syncState = syncState.copy(
                        isOnline = false,
                        syncStatusMessage = "Offline • Showing cached verses & duas",
                    )
                }
            }
        }
        val registered = runCatching {
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            cm?.registerNetworkCallback(request, callback)
            true
        }.getOrDefault(false)

        onDispose {
            if (registered) {
                runCatching { cm?.unregisterNetworkCallback(callback) }
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
    ) {
        val isCompactHeight = maxHeight < 460.dp
        val horizontalPad = ((maxWidth - 880.dp) / 2f).coerceAtLeast(16.dp)

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = if (isCompactHeight) 4.dp else 10.dp),
            ) {
                sections.forEachIndexed { idx, title ->
                    SegmentedButton(
                        selected = pagerState.currentPage == idx,
                        onClick = { scope.launch { pagerState.animateScrollToPage(idx) } },
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = sections.size),
                        modifier = Modifier.testTag("comfort_tab_$idx"),
                    ) {
                        Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            val heroBannerCard: @Composable () -> Unit = {
                Card(
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (isCompactHeight) 104.dp else 142.dp),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_comfort_banner_1797155544617),
                            contentDescription = "Serene healing and mercy illustration",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(14.dp),
                            contentAlignment = Alignment.BottomStart,
                        ) {
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = BrandDeepTeal.copy(alpha = 0.85f),
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                    Text(
                                        text = "Comfort, Patience & Mercy of Allah",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White,
                                    )
                                    Text(
                                        text = "Strength for dialysis days through revelation and Prophetic resilience",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFFC2F5E4),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            val manualSyncBar: @Composable () -> Unit = {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = if (syncState.isOnline) Icons.Default.CloudDone else Icons.Default.CloudOff,
                                contentDescription = null,
                                tint = if (syncState.isOnline) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = syncState.syncStatusMessage,
                                    style = MaterialTheme.typography.labelMedium,
                                )
                                if (syncState.lastSyncedMillis > 0L) {
                                    Text(
                                        text = "Updated ${syncFmt.format(Date(syncState.lastSyncedMillis))}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        FilledTonalButton(
                            onClick = { triggerOnlineSync() },
                            enabled = !syncState.isSyncing,
                            modifier = Modifier.testTag("comfort_refresh_button"),
                        ) {
                            if (syncState.isSyncing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Refresh insights",
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (syncState.isSyncing) "Syncing" else "New Insights",
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) { page ->
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = horizontalPad, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    item(key = "banner_$page") { heroBannerCard() }
                    item(key = "sync_bar_$page") { manualSyncBar() }

                    when (page) {
                        0 -> {
                            items(syncState.verses, key = { it.id }) { verse ->
                                Card(
                                    shape = MaterialTheme.shapes.large,
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(modifier = Modifier.padding(18.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            StatusPill(
                                                text = verse.surahRef,
                                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                                icon = Icons.AutoMirrored.Filled.MenuBook,
                                            )
                                            IconButton(
                                                onClick = {
                                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                        type = "text/plain"
                                                        putExtra(
                                                            Intent.EXTRA_TEXT,
                                                            "${verse.arabic}\n${verse.translation}\n— ${verse.surahRef}\n\nShared via Gurda Saathi"
                                                        )
                                                    }
                                                    context.startActivity(Intent.createChooser(shareIntent, "Share Verse"))
                                                },
                                                modifier = Modifier.testTag("share_verse_${verse.id}"),
                                            ) {
                                                Icon(Icons.Default.Share, contentDescription = "Share verse")
                                            }
                                        }
                                        Spacer(Modifier.height(10.dp))
                                        Text(
                                            text = verse.theme,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.secondary,
                                        )
                                        Spacer(Modifier.height(10.dp))
                                        Text(
                                            text = verse.arabic,
                                            style = MaterialTheme.typography.headlineSmall.copy(
                                                fontSize = 24.sp,
                                                lineHeight = 36.sp,
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            textAlign = TextAlign.End,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            text = verse.transliteration,
                                            style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            text = verse.translation,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Spacer(Modifier.height(10.dp))
                                        Surface(
                                            shape = MaterialTheme.shapes.medium,
                                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Text(
                                                text = verse.reflection,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.padding(12.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        1 -> {
                            items(syncState.stories, key = { it.id }) { story ->
                                var expanded by rememberSaveable(story.id) { mutableStateOf(true) }
                                Card(
                                    shape = MaterialTheme.shapes.large,
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { expanded = !expanded }
                                        .testTag("prophet_story_${story.id}"),
                                ) {
                                    Column(modifier = Modifier.padding(18.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = story.prophetName,
                                                    style = MaterialTheme.typography.titleLarge,
                                                    color = MaterialTheme.colorScheme.primary,
                                                )
                                                Text(
                                                    text = story.title,
                                                    style = MaterialTheme.typography.titleSmall,
                                                )
                                                Text(
                                                    text = story.quranRef,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.secondary,
                                                )
                                            }
                                            Icon(
                                                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                                contentDescription = "Toggle story details",
                                            )
                                        }

                                        AnimatedVisibility(visible = expanded) {
                                            Column {
                                                Spacer(Modifier.height(12.dp))
                                                Text(
                                                    text = "The Trial",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = MaterialTheme.colorScheme.secondary,
                                                )
                                                Spacer(Modifier.height(4.dp))
                                                Text(
                                                    text = story.trialSummary,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                )
                                                Spacer(Modifier.height(10.dp))
                                                Text(
                                                    text = "Patience & Allah's Mercy",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = MaterialTheme.colorScheme.primary,
                                                )
                                                Spacer(Modifier.height(4.dp))
                                                Text(
                                                    text = story.patienceLesson,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                )
                                                Spacer(Modifier.height(10.dp))
                                                Surface(
                                                    shape = MaterialTheme.shapes.medium,
                                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                                    modifier = Modifier.fillMaxWidth(),
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(12.dp),
                                                        verticalAlignment = Alignment.Top,
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.AutoAwesome,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.size(18.dp),
                                                        )
                                                        Spacer(Modifier.width(8.dp))
                                                        Text(
                                                            text = story.keyDuaOrVerse,
                                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        else -> {
                            items(syncState.duas, key = { it.id }) { dua ->
                                Card(
                                    shape = MaterialTheme.shapes.large,
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(modifier = Modifier.padding(18.dp)) {
                                        StatusPill(
                                            text = dua.occasion,
                                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                            icon = Icons.Default.Favorite,
                                        )
                                        Spacer(Modifier.height(10.dp))
                                        Text(dua.title, style = MaterialTheme.typography.titleMedium)
                                        Spacer(Modifier.height(10.dp))
                                        Text(
                                            text = dua.arabic,
                                            style = MaterialTheme.typography.headlineSmall.copy(
                                                fontSize = 23.sp,
                                                lineHeight = 36.sp,
                                            ),
                                            textAlign = TextAlign.End,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            text = dua.transliteration,
                                            style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            text = dua.translation,
                                            style = MaterialTheme.typography.bodyMedium,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

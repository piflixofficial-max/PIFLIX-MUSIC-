package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.ImageLoader
import com.example.R
import com.example.data.remote.PiFlixConfig
import com.example.domain.model.Track
import com.example.ui.components.ClayInsetBox
import com.example.ui.components.ClayPanel
import com.example.ui.components.CollapsingLargeEditorialTitle
import com.example.ui.components.CollapsingTopChrome
import com.example.ui.components.TerminalBadge
import com.example.ui.components.TrackArtwork
import com.example.ui.components.rememberScrollCondenseState
import com.example.ui.theme.PiFlixTheme
import com.example.ui.viewmodel.StatsPeriod
import com.example.ui.viewmodel.StatsUiState
import com.example.ui.viewmodel.WatchPartyUiState
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PartyAndStatsScreen(
    statsState: StatsUiState,
    partyState: WatchPartyUiState,
    currentTrack: Track?,
    imageLoader: ImageLoader,
    bottomContentPadding: PaddingValues,
    requestedTab: Int? = null,
    onConsumeRequestedTab: () -> Unit = {},
    onOpenDrawer: () -> Unit = {},
    onScrollCondenseChange: (Boolean) -> Unit = {},
    onSelectStatsPeriod: (StatsPeriod) -> Unit,
    onJoinCodeChange: (String) -> Unit,
    onJoinParty: () -> Unit,
    onHostFromCurrentTrack: (Track) -> Unit,
    onLeaveParty: () -> Unit,
    onChatInputChange: (String) -> Unit,
    onSendChat: () -> Unit
) {
    val colors = PiFlixTheme.colors
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    LaunchedEffect(requestedTab) {
        if (requestedTab != null && requestedTab in 0..1) {
            selectedTab = requestedTab
            onConsumeRequestedTab()
        }
    }

    val listState = rememberLazyListState()
    val condensed = rememberScrollCondenseState(listState)
    LaunchedEffect(condensed) { onScrollCondenseChange(condensed) }

    val screenTitle = if (selectedTab == 0) "./my_stats" else "LISTEN_PARTY // SYNC"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvasBg)
    ) {
        CollapsingTopChrome(
            compactTitle = screenTitle,
            badgeText = partyState.activeParty?.code,
            listState = listState,
            onOpenDrawer = onOpenDrawer
        )

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(colors.canvasBg),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 6.dp,
                bottom = bottomContentPadding.calculateBottomPadding() + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                CollapsingLargeEditorialTitle(
                    title = screenTitle,
                    trailingBadge = partyState.activeParty?.code,
                    badgeAccent = colors.accentGreen,
                    listState = listState
                )
            }

        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = colors.accentCrimson,
                        activeContentColor = Color.White,
                        inactiveContainerColor = colors.cardSurface,
                        inactiveContentColor = colors.textMuted
                    ),
                    modifier = Modifier.testTag("segment_stats_btn")
                ) {
                    Text(stringResource(R.string.segment_stats), style = MaterialTheme.typography.labelLarge)
                }
                SegmentedButton(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = colors.accentCrimson,
                        activeContentColor = Color.White,
                        inactiveContainerColor = colors.cardSurface,
                        inactiveContentColor = colors.textMuted
                    ),
                    modifier = Modifier.testTag("segment_party_btn")
                ) {
                    Text(stringResource(R.string.segment_party), style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        if (selectedTab == 0) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatsPeriod.entries.forEach { period ->
                        FilterChip(
                            selected = statsState.period == period,
                            onClick = { onSelectStatsPeriod(period) },
                            label = { Text(period.label, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.accentPrimary,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.testTag("stats_period_${period.apiValue}")
                        )
                    }
                }
            }

            if (statsState.isLoading) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = colors.accentCrimson)
                    }
                }
            } else {
                val stats = statsState.stats
                if (stats != null) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StatMetricCard(
                                label = stringResource(R.string.stat_total_plays),
                                value = stats.totalPlays.toString(),
                                accent = colors.accentCrimson,
                                modifier = Modifier.weight(1f)
                            )
                            StatMetricCard(
                                label = stringResource(R.string.stat_unique_songs),
                                value = stats.uniqueSongs.toString(),
                                accent = colors.accentCopperBright,
                                modifier = Modifier.weight(1f)
                            )
                            StatMetricCard(
                                label = stringResource(R.string.stat_minutes),
                                value = stats.minutes.toString(),
                                accent = colors.accentGreen,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    item {
                        Text(
                            text = stringResource(R.string.top_songs_header),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.accentCrimson
                        )
                    }
                    itemsIndexed(stats.songs, key = { _, s -> s.id }) { idx, song ->
                        ClayPanel(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = String.format(Locale.US, "%02d", idx + 1),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.accentCrimson,
                                    modifier = Modifier.width(30.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = song.title.uppercase(Locale.US),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = song.artist ?: "Unknown Artist",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.accentCrimson.copy(alpha = 0.9f),
                                        maxLines = 1
                                    )
                                }
                                TerminalBadge(text = "${song.plays} PLAYS", accent = colors.accentCopperBright)
                            }
                        }
                    }

                    item {
                        Text(
                            text = stringResource(R.string.top_artists_header),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.accentCopperBright
                        )
                    }
                    itemsIndexed(stats.artists, key = { idx, a -> "${a.artist}_$idx" }) { idx, art ->
                        ClayPanel(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = String.format(Locale.US, "%02d", idx + 1),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.accentCopperBright,
                                    modifier = Modifier.width(30.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = (art.artist ?: "Unknown Artist").uppercase(Locale.US),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = colors.textPrimary,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = "${art.songs} unique tracks",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textMuted
                                    )
                                }
                                TerminalBadge(text = "${art.plays} PLAYS", accent = colors.accentCrimson)
                            }
                        }
                    }
                }
            }
        } else {
            val active = partyState.activeParty
            if (active == null) {
                item {
                    ClayPanel(modifier = Modifier.fillMaxWidth(), accentLeftBar = true) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Icon(
                                imageVector = Icons.Default.Groups,
                                contentDescription = null,
                                tint = colors.accentCrimson,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = stringResource(R.string.party_empty_title),
                                style = MaterialTheme.typography.headlineMedium,
                                color = colors.textPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.party_empty_sub),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textMuted
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = { currentTrack?.let(onHostFromCurrentTrack) },
                                enabled = currentTrack != null && !partyState.isBusy,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.accentCrimson,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("party_host_btn")
                            ) {
                                Text(
                                    text = if (currentTrack != null) {
                                        "${stringResource(R.string.party_create_btn)} (${currentTrack.title})"
                                    } else {
                                        "Play a track first to Host Party"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = partyState.joinCodeInput,
                                    onValueChange = onJoinCodeChange,
                                    placeholder = { Text(stringResource(R.string.party_code_hint)) },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("party_join_code_input")
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    onClick = onJoinParty,
                                    enabled = !partyState.isBusy,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.accentPrimary,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 52.dp)
                                        .testTag("party_join_btn")
                                ) {
                                    Text(stringResource(R.string.party_join_btn), style = MaterialTheme.typography.labelLarge)
                                }
                            }
                            if (!partyState.errorMessage.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                TerminalBadge(text = partyState.errorMessage, accent = colors.accentCrimson)
                            }
                        }
                    }
                }
            } else {
                // Active Watch Party Room
                item {
                    ClayPanel(modifier = Modifier.fillMaxWidth(), accentLeftBar = true) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "ROOM ${active.code}",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = colors.accentCrimson
                                    )
                                    Text(
                                        text = partyState.syncStatus ?: "Host: ${active.hostName}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.accentGreen
                                    )
                                }
                                Button(
                                    onClick = onLeaveParty,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.cardElevated,
                                        contentColor = colors.accentCrimson
                                    ),
                                    modifier = Modifier.testTag("party_leave_btn")
                                ) {
                                    Text(stringResource(R.string.party_leave_btn), style = MaterialTheme.typography.labelLarge)
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                active.members.forEach { member ->
                                    TerminalBadge(
                                        text = if (member.isHost) "${member.username} [HOST]" else member.username,
                                        accent = if (member.isHost) colors.accentCrimson else colors.accentCopperBright
                                    )
                                }
                            }
                            active.track?.let { t ->
                                Spacer(modifier = Modifier.height(14.dp))
                                ClayInsetBox(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        TrackArtwork(
                                            model = PiFlixConfig.resolveUrl(t.poster),
                                            imageLoader = imageLoader,
                                            contentDescription = t.title,
                                            modifier = Modifier.size(48.dp)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = t.title.uppercase(Locale.US),
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                color = colors.textPrimary
                                            )
                                            Text(
                                                text = t.artist.orEmpty(),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.accentCrimson
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                items(active.chat, key = { it.id }) { msg ->
                    val isSystem = msg.user == "SYS"
                    ClayPanel(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        elevated = !isSystem
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = msg.user,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSystem) colors.accentCopperBright else colors.accentCrimson
                                )
                                Text(
                                    text = msg.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textPrimary
                                )
                            }
                            Text(
                                text = msg.ts,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textMuted
                            )
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = partyState.chatInput,
                            onValueChange = onChatInputChange,
                            placeholder = { Text(stringResource(R.string.party_chat_hint)) },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("party_chat_input")
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        IconButton(
                            onClick = onSendChat,
                            modifier = Modifier
                                .size(52.dp)
                                .background(colors.accentCrimson, RoundedCornerShape(14.dp))
                                .testTag("party_chat_send_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = stringResource(R.string.party_send_cd),
                                tint = Color.White
                            )
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun StatMetricCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val colors = PiFlixTheme.colors
    ClayInsetBox(modifier = modifier, shape = RoundedCornerShape(16.dp)) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = accent)
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = value, style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
        }
    }
}

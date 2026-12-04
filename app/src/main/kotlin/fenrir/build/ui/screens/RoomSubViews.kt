package fenrir.build.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Reply
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import fenrir.build.data.model.AccountabilityPair
import fenrir.build.data.model.ROOM_CHAT_THEMES
import fenrir.build.data.model.ReplyQuote
import fenrir.build.data.model.RoomChallenge
import fenrir.build.data.model.RoomChallengeProgress
import fenrir.build.data.model.RoomGoal
import fenrir.build.data.model.RoomMember
import fenrir.build.data.model.RoomMessage
import fenrir.build.data.model.SessionReaction
import fenrir.build.data.model.StudyRoom
import fenrir.build.data.model.StudySession
import fenrir.build.data.model.StudyTimeEngine
import fenrir.build.data.model.Subject
import fenrir.build.data.model.formatDurationShort
import kotlinx.coroutines.delay
import fenrir.build.ui.theme.ClayButton
import fenrir.build.ui.theme.EditorialCard
import fenrir.build.ui.theme.EditorialOutlinedButton
import fenrir.build.ui.theme.EditorialPill
import fenrir.build.ui.theme.EditorialProgressBar
import fenrir.build.ui.theme.FenrirTheme
import fenrir.build.ui.theme.HairlineDivider
import fenrir.build.ui.theme.MonoLabel
import fenrir.build.ui.theme.TabularMonoStyle
import fenrir.build.ui.theme.parseHexColor
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val CHAT_QUICK_EMOJIS = listOf("👍", "❤️", "😂", "🔥", "😮", "🎯")
private val FEED_REACTIONS = listOf("🔥", "✅", "📚", "💪", "⚡")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoomChatTab(
    room: StudyRoom,
    currentUid: String,
    members: List<RoomMember>,
    messages: List<RoomMessage>,
    chatThemeId: String = room.chatTheme,
    onSelectChatTheme: (String) -> Unit = {},
    onSend: (String, ReplyQuote?, List<String>, Boolean) -> Unit,
    onReact: (RoomMessage, String) -> Unit,
) {
    val palette = FenrirTheme.palette
    val theme = ROOM_CHAT_THEMES.firstOrNull { it.id == chatThemeId } ?: ROOM_CHAT_THEMES.first()
    val ownBg = theme.resolvedOwnBg(palette.isDark)
    val ownText = theme.resolvedOwnText(palette.isDark)
    val tintBg = theme.resolvedTintBg(palette.isDark)

    var inputText by remember { mutableStateOf("") }
    var replyingTo by remember { mutableStateOf<RoomMessage?>(null) }
    var activeMsgId by remember { mutableStateOf<String?>(null) }
    var showAllMessages by remember { mutableStateOf(false) }
    var showPalettePicker by remember { mutableStateOf(false) }
    var forcePing by remember { mutableStateOf(false) }
    var selectedMentionIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    val timeFmt = remember { DateTimeFormatter.ofPattern("HH:mm") }
    val peers = remember(members, currentUid) { members.filter { it.userId != currentUid } }
    val visibleMessages = remember(messages, showAllMessages) {
        if (showAllMessages) messages.takeLast(50) else messages.takeLast(8)
    }

    EditorialCard(
        containerColor = palette.surface,
        contentPadding = PaddingValues(0.dp),
    ) {
        Column(modifier = Modifier.background(tintBg)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.surfaceSoft)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Room Chat · # ${room.name}",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.ink,
                    modifier = Modifier.weight(1f),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        onClick = { showPalettePicker = !showPalettePicker },
                        shape = CircleShape,
                        color = if (showPalettePicker) palette.highlight else palette.surface,
                        border = BorderStroke(1.dp, palette.line.copy(alpha = 0.45f)),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        ) {
                            Box(Modifier.size(9.dp).clip(CircleShape).background(ownBg))
                            Icon(Icons.Outlined.Palette, "Chat palette", tint = palette.ink, modifier = Modifier.size(13.dp))
                        }
                    }
                    if (messages.size > 8) {
                        Surface(
                            onClick = { showAllMessages = !showAllMessages },
                            shape = CircleShape,
                            color = palette.surface,
                            border = BorderStroke(1.dp, palette.line.copy(alpha = 0.4f)),
                        ) {
                            Text(
                                text = if (showAllMessages) "Recent" else "All (${messages.size})",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.ink,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            )
                        }
                    }
                    EditorialPill(text = "LIVE", containerColor = palette.highlight)
                }
            }

            if (showPalettePicker) {
                HairlineDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.surfaceSoft)
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ROOM_CHAT_THEMES.forEach { option ->
                        val active = theme.id == option.id
                        val swatch = option.resolvedOwnBg(palette.isDark)
                        Surface(
                            onClick = {
                                onSelectChatTheme(option.id)
                                showPalettePicker = false
                            },
                            shape = CircleShape,
                            color = if (active) palette.highlight else palette.surface,
                            border = BorderStroke(1.dp, if (active) palette.line else palette.lineSubtle),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            ) {
                                Box(Modifier.size(10.dp).clip(CircleShape).background(swatch))
                                Text(option.label, style = MaterialTheme.typography.labelSmall, color = palette.ink)
                            }
                        }
                    }
                }
            }

            HairlineDivider()

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (visibleMessages.isEmpty()) {
                    Text(
                        text = "No messages yet. Check in with your room peers below.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.inkMuted,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                }

                visibleMessages.forEach { msg ->
                    if (msg.type == "system") {
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Surface(
                                shape = CircleShape,
                                color = palette.surfaceSoft,
                                border = BorderStroke(1.dp, palette.line.copy(alpha = 0.2f)),
                            ) {
                                Text(
                                    text = msg.text,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.inkMuted,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                    } else {
                        val isOwn = msg.userId == currentUid
                        val isPinged = msg.forcePing || currentUid in msg.mentions
                        val timeStr = runCatching {
                            Instant.parse(msg.createdAt).atZone(ZoneId.systemDefault()).format(timeFmt)
                        }.getOrDefault("")

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = if (isOwn) Alignment.End else Alignment.Start,
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = if (isOwn) "You" else msg.displayName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.ink,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                if (isPinged) {
                                    Surface(
                                        shape = CircleShape,
                                        color = palette.highlight,
                                        border = BorderStroke(1.dp, palette.line.copy(alpha = 0.5f)),
                                    ) {
                                        Text(
                                            text = "PING",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                            color = palette.ink,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                        )
                                    }
                                }
                                Text(timeStr, style = MaterialTheme.typography.labelSmall, color = palette.inkMuted)
                            }

                            msg.replyTo?.let { rq ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = palette.surfaceSoft,
                                    border = BorderStroke(1.dp, palette.line.copy(alpha = 0.2f)),
                                    modifier = Modifier.padding(top = 4.dp),
                                ) {
                                    Text(
                                        text = "${rq.displayName}: ${rq.text ?: "Photo"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.inkMuted,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    )
                                }
                            }

                            Surface(
                                onClick = { activeMsgId = if (activeMsgId == msg.id) null else msg.id },
                                shape = RoundedCornerShape(16.dp),
                                color = when {
                                    isOwn -> ownBg
                                    isPinged -> palette.highlight
                                    else -> palette.surfaceSoft
                                },
                                border = BorderStroke(
                                    1.dp,
                                    when {
                                        isOwn || isPinged -> palette.line
                                        else -> palette.line.copy(alpha = 0.35f)
                                    },
                                ),
                                modifier = Modifier.padding(top = 3.dp).heightIn(min = 36.dp),
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp)) {
                                    if (!msg.imageUrl.isNullOrBlank() && !msg.imageDeleted) {
                                        AsyncImage(
                                            model = msg.imageUrl,
                                            contentDescription = "Photo attachment",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(width = 180.dp, height = 140.dp)
                                                .clip(RoundedCornerShape(12.dp)),
                                        )
                                        if (msg.text.isNotBlank()) Spacer(Modifier.height(6.dp))
                                    } else if (msg.imageDeleted) {
                                        Text(
                                            text = "Photo deleted",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (isOwn) ownText else palette.inkMuted,
                                        )
                                    }
                                    if (msg.text.isNotBlank()) {
                                        Text(
                                            text = msg.text,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (isOwn) ownText else palette.ink,
                                        )
                                    }
                                }
                            }

                            if (activeMsgId == msg.id) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(top = 4.dp),
                                ) {
                                    Surface(
                                        onClick = {
                                            replyingTo = msg
                                            activeMsgId = null
                                        },
                                        shape = CircleShape,
                                        color = palette.surfaceSoft,
                                        border = BorderStroke(1.dp, palette.line.copy(alpha = 0.4f)),
                                    ) {
                                        Icon(Icons.AutoMirrored.Outlined.Reply, "Reply", modifier = Modifier.padding(6.dp).size(14.dp), tint = palette.ink)
                                    }
                                    CHAT_QUICK_EMOJIS.forEach { emoji ->
                                        Surface(
                                            onClick = {
                                                onReact(msg, emoji)
                                                activeMsgId = null
                                            },
                                            shape = CircleShape,
                                            color = palette.surfaceSoft,
                                            border = BorderStroke(1.dp, palette.line.copy(alpha = 0.35f)),
                                        ) {
                                            Text(emoji, modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp))
                                        }
                                    }
                                }
                            }

                            val activeReactions = msg.reactions.filter { it.value.isNotEmpty() }
                            if (activeReactions.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(top = 4.dp),
                                ) {
                                    activeReactions.forEach { (emoji, uids) ->
                                        val mine = currentUid in uids
                                        Surface(
                                            onClick = { onReact(msg, emoji) },
                                            shape = CircleShape,
                                            color = if (mine) palette.highlight else palette.surfaceSoft,
                                            border = BorderStroke(1.dp, if (mine) palette.line else palette.lineSubtle),
                                        ) {
                                            Text(
                                                text = "$emoji ${uids.size}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.ink,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            HairlineDivider()

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.surfaceSoft)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                replyingTo?.let { target ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.surface,
                        border = BorderStroke(1.dp, palette.line.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Replying to ${target.displayName}: ${target.text}",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.inkMuted,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                            )
                            Icon(
                                Icons.Outlined.Close,
                                contentDescription = "Cancel reply",
                                tint = palette.inkMuted,
                                modifier = Modifier.size(16.dp).clickable { replyingTo = null },
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        onClick = { forcePing = !forcePing },
                        shape = CircleShape,
                        color = if (forcePing) palette.highlight else palette.surface,
                        border = BorderStroke(1.dp, if (forcePing) palette.line else palette.line.copy(alpha = 0.35f)),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        ) {
                            Icon(
                                Icons.Outlined.NotificationsActive,
                                contentDescription = "Force ping",
                                tint = palette.ink,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = if (forcePing) "Force Ping ON" else "Force Ping",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.ink,
                                fontWeight = if (forcePing) FontWeight.Bold else FontWeight.Medium,
                            )
                        }
                    }

                    if (peers.isNotEmpty()) {
                        Surface(
                            onClick = {
                                selectedMentionIds = peers.map { it.userId }.toSet()
                                forcePing = true
                                if (!inputText.contains("@everyone", ignoreCase = true)) {
                                    inputText = if (inputText.isBlank()) "@everyone " else "$inputText @everyone "
                                }
                            },
                            shape = CircleShape,
                            color = palette.surface,
                            border = BorderStroke(1.dp, palette.line.copy(alpha = 0.3f)),
                        ) {
                            Text(
                                text = "@everyone",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.inkMuted,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            )
                        }
                    }

                    peers.forEach { peer ->
                        val firstName = peer.displayName.trim().substringBefore(" ").ifBlank { "Member" }
                        val picked = peer.userId in selectedMentionIds
                        Surface(
                            onClick = {
                                if (picked) {
                                    selectedMentionIds = selectedMentionIds - peer.userId
                                } else {
                                    selectedMentionIds = selectedMentionIds + peer.userId
                                    val tag = "@$firstName"
                                    if (!inputText.contains(tag, ignoreCase = true)) {
                                        inputText = if (inputText.isBlank()) "$tag " else "$inputText $tag "
                                    }
                                }
                            },
                            shape = CircleShape,
                            color = if (picked) palette.accentSoft else palette.surface,
                            border = BorderStroke(1.dp, if (picked) palette.line else palette.line.copy(alpha = 0.3f)),
                        ) {
                            Text(
                                text = "@$firstName",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.ink,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        placeholder = { Text(if (forcePing) "Urgent ping message..." else "Write a message or @ping...") },
                        maxLines = 3,
                        modifier = Modifier.weight(1f),
                    )
                    Surface(
                        onClick = {
                            if (inputText.isNotBlank()) {
                                val quote = replyingTo?.let { ReplyQuote(it.id, it.displayName, it.text, it.imageUrl) }
                                val lower = inputText.lowercase()
                                val autoMatchedIds = buildSet {
                                    addAll(selectedMentionIds)
                                    if (lower.contains("@everyone") || lower.contains("@all")) {
                                        addAll(peers.map { it.userId })
                                    } else {
                                        peers.forEach { p ->
                                            val full = p.displayName.trim().lowercase()
                                            val first = full.substringBefore(" ")
                                            if ((full.isNotBlank() && lower.contains("@$full")) ||
                                                (first.length >= 2 && lower.contains("@$first"))
                                            ) {
                                                add(p.userId)
                                            }
                                        }
                                    }
                                }.toList()
                                val shouldForcePing = forcePing || autoMatchedIds.isNotEmpty()
                                onSend(inputText, quote, autoMatchedIds, shouldForcePing)
                                inputText = ""
                                replyingTo = null
                                selectedMentionIds = emptySet()
                                forcePing = false
                            }
                        },
                        shape = CircleShape,
                        color = ownBg,
                        border = BorderStroke(1.dp, palette.line),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Outlined.Send,
                            contentDescription = "Send",
                            tint = ownText,
                            modifier = Modifier.padding(12.dp).size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun RoomGoalsAndChallengesTab(
    currentUid: String,
    isOwner: Boolean,
    members: List<RoomMember>,
    goals: List<RoomGoal>,
    challenges: List<RoomChallenge>,
    progressList: List<RoomChallengeProgress>,
    onAddGoal: (String, String) -> Unit,
    onToggleGoal: (RoomGoal) -> Unit,
    onCreateChallenge: (String, String, Double, Int) -> Unit,
    onJoinChallenge: (String) -> Unit,
) {
    val palette = FenrirTheme.palette
    var addGoalOpen by remember { mutableStateOf(false) }
    var addChallengeOpen by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MonoLabel(text = "Shared Room Goals (${goals.size})")
            EditorialOutlinedButton(
                onClick = { addGoalOpen = true },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Icon(Icons.Outlined.Add, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Add Goal", style = MaterialTheme.typography.bodySmall)
            }
        }

        if (goals.isEmpty()) {
            EditorialCard(containerColor = palette.surfaceSoft) {
                Text("No shared goals yet. Post a study target for today.", style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
            }
        } else {
            goals.forEach { goal ->
                EditorialCard(
                    onClick = { onToggleGoal(goal) },
                    containerColor = palette.surface,
                    contentPadding = PaddingValues(14.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (goal.completed) palette.accent else palette.surfaceSoft,
                            border = BorderStroke(1.dp, palette.line),
                            modifier = Modifier.size(28.dp),
                        ) {
                            if (goal.completed) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Outlined.Check, null, tint = palette.ink, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(goal.text, style = MaterialTheme.typography.bodyMedium, color = palette.ink, fontWeight = FontWeight.Medium)
                            Text("${goal.displayName} · ${goal.targetDate}", style = MaterialTheme.typography.labelSmall, color = palette.inkMuted)
                        }
                    }
                }
            }
        }

        HairlineDivider()

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MonoLabel(text = "Challenges (${challenges.size})")
            if (isOwner) {
                EditorialOutlinedButton(
                    onClick = { addChallengeOpen = true },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Icon(Icons.Outlined.Add, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New Challenge", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        challenges.forEach { ch ->
            val joined = currentUid in ch.participantIds
            val chProg = progressList.filter { it.challengeId == ch.id }
            EditorialCard(containerColor = palette.surface) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ch.title, style = MaterialTheme.typography.titleMedium, color = palette.ink)
                            if (ch.description.isNotBlank()) {
                                Text(ch.description, style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
                            }
                        }
                        EditorialPill(text = "${ch.targetHours.toInt()}h goal", containerColor = palette.highlight)
                    }
                    chProg.forEach { p ->
                        val name = members.firstOrNull { it.userId == p.userId }?.displayName ?: "Member"
                        val pct = (p.hoursLogged / ch.targetHours).toFloat().coerceIn(0f, 1f)
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(name, style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
                                Text("%.1fh".format(p.hoursLogged), style = TabularMonoStyle.copy(fontSize = 12.sp), color = palette.ink)
                            }
                            EditorialProgressBar(progress = pct, height = 7.dp)
                        }
                    }
                    if (!joined) {
                        ClayButton(onClick = { onJoinChallenge(ch.id) }, modifier = Modifier.fillMaxWidth()) {
                            Text("Join Challenge", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }

    if (addGoalOpen) {
        var goalText by remember { mutableStateOf("") }
        var dateIdx by remember { mutableIntStateOf(0) }
        val dates = remember {
            val today = LocalDate.now()
            listOf("Today" to today.toString(), "Tomorrow" to today.plusDays(1).toString())
        }
        AlertDialog(
            onDismissRequest = { addGoalOpen = false },
            title = { Text("Add Room Goal") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = goalText, onValueChange = { goalText = it }, label = { Text("Goal target") })
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        dates.forEachIndexed { idx, (lbl, _) ->
                            Surface(
                                onClick = { dateIdx = idx },
                                shape = CircleShape,
                                color = if (dateIdx == idx) palette.highlight else palette.surfaceSoft,
                                border = BorderStroke(1.dp, palette.line),
                            ) {
                                Text(lbl, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                ClayButton(
                    onClick = {
                        if (goalText.isNotBlank()) {
                            onAddGoal(goalText, dates[dateIdx].second)
                            addGoalOpen = false
                        }
                    },
                    enabled = goalText.isNotBlank(),
                ) { Text("Post Goal") }
            },
            dismissButton = { TextButton(onClick = { addGoalOpen = false }) { Text("Cancel") } },
        )
    }

    if (addChallengeOpen) {
        var title by remember { mutableStateOf("") }
        var hours by remember { mutableStateOf("20") }
        AlertDialog(
            onDismissRequest = { addChallengeOpen = false },
            title = { Text("Create Room Challenge") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Challenge title") })
                    OutlinedTextField(value = hours, onValueChange = { hours = it.filter { c -> c.isDigit() } }, label = { Text("Target Hours") })
                }
            },
            confirmButton = {
                ClayButton(
                    onClick = {
                        if (title.isNotBlank()) {
                            onCreateChallenge(title, "", hours.toDoubleOrNull() ?: 20.0, 14)
                            addChallengeOpen = false
                        }
                    },
                    enabled = title.isNotBlank(),
                ) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { addChallengeOpen = false }) { Text("Cancel") } },
        )
    }
}

@Composable
fun RoomLeaderboardTab(members: List<RoomMember>, currentUid: String) {
    val palette = FenrirTheme.palette
    var period by remember { mutableStateOf("today") }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val hasRunning = members.any { it.timerStatus == "running" }

    LaunchedEffect(hasRunning) {
        nowMs = System.currentTimeMillis()
        while (hasRunning) {
            delay(1000L)
            nowMs = System.currentTimeMillis()
        }
    }

    val ranked = members
        .map { m -> m to StudyTimeEngine.getEffectiveMemberPeriodStats(m, period, nowMs) }
        .sortedByDescending { it.second.first }

    EditorialCard(containerColor = palette.surface) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Leaderboard", style = MaterialTheme.typography.titleLarge, color = palette.ink)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("today" to "Day", "weekly" to "Week", "monthly" to "Month").forEach { (id, lbl) ->
                        val active = period == id
                        Surface(
                            onClick = { period = id },
                            shape = CircleShape,
                            color = if (active) palette.ink else palette.surfaceSoft,
                            border = BorderStroke(1.dp, palette.line.copy(alpha = 0.4f)),
                        ) {
                            Text(
                                text = lbl,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) palette.surface else palette.ink,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }

            if (ranked.isEmpty()) {
                Text("No members ranked yet.", style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
            } else {
                ranked.forEachIndexed { idx, (m, pairStats) ->
                    val (sec, count) = pairStats
                    val isMe = m.userId == currentUid
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isMe) palette.highlight.copy(alpha = 0.55f) else palette.surfaceSoft,
                        border = BorderStroke(1.dp, if (isMe) palette.line else palette.lineSubtle),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text("#${idx + 1}", style = TabularMonoStyle.copy(fontWeight = FontWeight.Bold), color = palette.ink)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(m.displayName.ifBlank { "Member" }, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = palette.ink)
                                Text(
                                    text = if (m.timerStatus == "running") "$count sessions · Live" else "$count sessions",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.inkMuted,
                                )
                            }
                            Text(formatDurationShort(sec), style = TabularMonoStyle.copy(fontWeight = FontWeight.Bold), color = palette.ink)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RoomAnalyticsTab(
    members: List<RoomMember>,
    recentSessions: List<StudySession>,
    subjects: List<Subject>,
) {
    val palette = FenrirTheme.palette
    val nowMs = System.currentTimeMillis()
    val keys = remember(nowMs) { StudyTimeEngine.getPeriodKeys(nowMs) }
    val totalToday = members.sumOf { StudyTimeEngine.getEffectiveMemberPeriodStats(it, "today", nowMs).first }
    val totalWeek = members.sumOf { StudyTimeEngine.getEffectiveMemberPeriodStats(it, "weekly", nowMs).first }
    val dayTotals = remember(recentSessions) {
        StudyTimeEngine.sliceSessionsByDate(recentSessions, 14).associate { it.first.toString() to it.second }
    }
    val roomInsights = remember(recentSessions, subjects) {
        StudyTimeEngine.computeStudyStatistics(recentSessions, subjects, 2.0, nowMs)
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        EditorialCard(containerColor = palette.surface) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MonoLabel(text = "Collective Output")
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    StatMiniTile("Today (Room)", formatDurationShort(totalToday), Modifier.weight(1f))
                    StatMiniTile("This Week", formatDurationShort(totalWeek), Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    StatMiniTile("Avg Block", formatDurationShort(roomInsights.avgContinuousSeconds), Modifier.weight(1f))
                    StatMiniTile("Longest Block", formatDurationShort(roomInsights.maxContinuousSeconds), Modifier.weight(1f))
                }
                MonoLabel(text = "Last 14 Days Activity")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    val today = LocalDate.now()
                    for (i in 13 downTo 0) {
                        val key = today.minusDays(i.toLong()).toString()
                        val sec = dayTotals[key] ?: 0
                        val fill = when {
                            sec == 0 -> palette.surfaceMuted
                            sec < 3600 -> palette.accentSoft
                            sec < 10800 -> palette.accent.copy(alpha = 0.65f)
                            else -> palette.accent
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(22.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(fill)
                        )
                    }
                }
            }
        }

        EditorialCard(containerColor = palette.surface) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MonoLabel(text = "20-Min Continuous Focus Histogram")
                val maxHist = (roomInsights.focusHistogram.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1)
                Row(
                    modifier = Modifier.fillMaxWidth().height(92.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    roomInsights.focusHistogram.forEach { b ->
                        val frac = if (b.count > 0) (b.count.toFloat() / maxHist).coerceIn(0.14f, 1f) else 0.06f
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom,
                        ) {
                            if (b.count > 0) {
                                Text(b.count.toString(), style = TabularMonoStyle.copy(fontSize = 10.sp), color = palette.ink)
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height((60f * frac).dp)
                                    .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                    .background(if (b.count > 0) palette.accent else palette.surfaceMuted)
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = b.label.replace("0–", ""),
                                style = TabularMonoStyle.copy(fontSize = 8.sp),
                                color = palette.inkMuted,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        EditorialCard(containerColor = palette.surface) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MonoLabel(text = "Room Subject Breakdown Today")
                val combined = remember(members, keys.todayDateKey) {
                    val map = mutableMapOf<String, Pair<String, Int>>()
                    members.forEach { m ->
                        val fresh = m.todayStatsDate.isBlank() || m.todayStatsDate == keys.todayDateKey
                        if (fresh) {
                            m.todaySubjectBreakdown.forEach { b ->
                                val cur = map[b.name]
                                map[b.name] = b.color to ((cur?.second ?: 0) + b.seconds)
                            }
                        }
                    }
                    map.entries.sortedByDescending { it.value.second }
                }
                if (combined.isEmpty()) {
                    Text("No room subject study logged yet today.", style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
                } else {
                    val maxSec = combined.first().value.second.coerceAtLeast(1)
                    combined.forEach { (name, pair) ->
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(name, style = MaterialTheme.typography.bodySmall, color = palette.ink)
                                Text(formatDurationShort(pair.second), style = TabularMonoStyle.copy(fontSize = 12.sp), color = palette.ink)
                            }
                            EditorialProgressBar(
                                progress = pair.second.toFloat() / maxSec.toFloat(),
                                fillColor = parseHexColor(pair.first),
                                height = 8.dp,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatMiniTile(label: String, value: String, modifier: Modifier = Modifier) {
    val palette = FenrirTheme.palette
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = palette.surfaceSoft,
        border = BorderStroke(1.dp, palette.line.copy(alpha = 0.2f)),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            MonoLabel(text = label)
            Spacer(Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.headlineMedium, color = palette.ink, fontWeight = FontWeight.Bold)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoomActivityTab(
    currentUid: String,
    members: List<RoomMember>,
    recentSessions: List<StudySession>,
    pairs: List<AccountabilityPair>,
    reactions: List<SessionReaction>,
    onToggleSessionReaction: (String, String, String?) -> Unit,
    onPairUp: (String) -> Unit,
    onUnpair: (String) -> Unit,
) {
    val palette = FenrirTheme.palette
    val myPair = pairs.firstOrNull { currentUid in it.userIds }
    val pairedIds = pairs.flatMap { it.userIds }.toSet()
    val partner = myPair?.userIds?.firstOrNull { it != currentUid }?.let { pid ->
        members.firstOrNull { it.userId == pid }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        EditorialCard(containerColor = palette.surface) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MonoLabel(text = "Accountability Partner")
                if (myPair != null && partner != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(partner.displayName, style = MaterialTheme.typography.titleMedium, color = palette.ink)
                            Text("Check-in reminder · ${myPair.checkInTime}", style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
                        }
                        EditorialOutlinedButton(onClick = { onUnpair(myPair.id) }) {
                            Text("Unpair", color = palette.danger)
                        }
                    }
                } else {
                    val available = members.filter { it.userId != currentUid && it.userId !in pairedIds }
                    if (available.isEmpty()) {
                        Text("All room peers are paired or waiting for members.", style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
                    } else {
                        available.forEach { candidate ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(candidate.displayName, style = MaterialTheme.typography.bodyMedium, color = palette.ink)
                                EditorialOutlinedButton(onClick = { onPairUp(candidate.userId) }) {
                                    Text("Pair Up")
                                }
                            }
                        }
                    }
                }
            }
        }

        MonoLabel(text = "Recent Room Activity")
        if (recentSessions.isEmpty()) {
            EditorialCard(containerColor = palette.surfaceSoft) {
                Text("No recorded sessions from peers yet.", style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
            }
        } else {
            recentSessions.take(15).forEach { sess ->
                val member = members.firstOrNull { it.userId == sess.userId }
                val sessReacts = reactions.filter { it.sessionId == sess.id }
                EditorialCard(containerColor = palette.surface, contentPadding = PaddingValues(14.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(member?.displayName ?: "Member", style = MaterialTheme.typography.titleMedium, color = palette.ink)
                            EditorialPill(text = formatDurationShort(sess.duration))
                        }
                        Text(
                            text = "Completed ${sess.mode} block · Score ${sess.focusScore}%",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.inkMuted,
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FEED_REACTIONS.forEach { emoji ->
                                val matching = sessReacts.filter { it.emoji == emoji }
                                val own = matching.firstOrNull { it.fromUserId == currentUid }
                                Surface(
                                    onClick = { onToggleSessionReaction(sess.id, emoji, own?.id) },
                                    shape = CircleShape,
                                    color = if (own != null) palette.highlight else palette.surfaceSoft,
                                    border = BorderStroke(1.dp, if (own != null) palette.line else palette.lineSubtle),
                                ) {
                                    Text(
                                        text = if (matching.isNotEmpty()) "$emoji ${matching.size}" else emoji,
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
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

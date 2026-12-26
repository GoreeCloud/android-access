package com.goreecloud.androidaccess

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.goreecloud.androidaccess.helper.Filled
import com.goreecloud.androidaccess.helper.Heading
import com.goreecloud.androidaccess.helper.HelperColors
import com.goreecloud.androidaccess.helper.HelperWords
import com.goreecloud.androidaccess.helper.Outlined
import com.goreecloud.androidaccess.helper.TimeChoice
import com.goreecloud.androidaccess.helper.Wizard
import com.goreecloud.androidaccess.helper.short
import kotlinx.coroutines.delay

/** Practice with made-up apps. [lab] decides everything; [refresh] reads it again. */
@Composable internal fun PracticePage(colors: HelperColors, lab: PolicyLab, state: Snapshot, refresh: () -> Unit) = when {
    state.mode == LabMode.ACTIVE -> PracticeRunning(colors, lab, state, refresh)
    state.mode == LabMode.LOCKED && state.lockReason != LockReason.COLD_START -> PracticeLocked(colors, state) { lab.reset(); refresh() }
    else -> PracticeStart(colors, enabled = state.foreground && state.now >= 0) { lab.practice(); refresh() }
}

/** Every new process begins locked. Pressing the button is the yes that opens it, and it starts nothing else. */
internal fun PolicyLab.practice(): Boolean {
    if (snapshot().lockReason == LockReason.COLD_START) reset()
    return start()
}

@Composable private fun PracticeStart(colors: HelperColors, enabled: Boolean, onStart: () -> Unit) {
    AppPage({ if (enabled) Filled(colors, "Start practice", onStart) else Outlined(colors, "Start practice", enabled = false) {} }) {
        Art(280) {
            line("M92 86h152", colors.cable, 7f, dots = true)
            madeUpApp(DemoClient.STORE, colors.cable, 0f, 42f, 88f)
            line("M178 186v-14a44 44 0 0 1 44-44h22", colors.cable, 7f, dots = true)
            madeUpApp(DemoClient.DIAGNOSTICS, colors.cable, 134f, 192f, 88f)
            block(colors.mint, 258f, 26f, 140f, 254f, 30f)
            line("M288 126l20 20-20 20M318 170h22", colors.onMint, 11f)
        }
        Heading("Practice with made\u2011up apps", Modifier.padding(top = 32.dp))
        Words("Give access, take it back, and see what gets written down. Nothing real is read.", colors, Modifier.padding(top = 14.dp), large = true)
    }
}

@Composable private fun PracticeRunning(colors: HelperColors, lab: PolicyLab, state: Snapshot, refresh: () -> Unit) {
    val sessions = visibleDemoSessions(state)
    AppPage({
        Outlined(colors, "Stop practice") { lab.stop(); refresh() }
        Filled(colors, "Lock") { lab.lockdown(); refresh() }
    }) {
        Heading("Practice", Modifier.padding(top = 16.dp))
        // What the last read gave, for a moment. Otherwise a reminder that none of this is real.
        Text(state.lastResult?.let(::resultInWords) ?: "Made-up apps. Nothing real is read.",
            Modifier.padding(top = 4.dp).semantics { liveRegion = LiveRegionMode.Polite },
            color = if (state.lastResult == null) colors.soft else colors.cableText, fontSize = 16.sp, lineHeight = 24.sp)
        LaunchedEffect(state.lastResult) { if (state.lastResult != null) { delay(8_000); lab.clearResult(); refresh() } }
        val tipFor = sessions.firstOrNull { !it.once }
        DemoClient.entries.forEach { client ->
            Row(Modifier.fillMaxWidth().padding(top = if (short) 8.dp else 20.dp).heightIn(min = 56.dp).drawBehind { madeUpApp(client, colors.cable, 2f, 6f, 44f) }
                .padding(start = 64.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(client.label, Modifier.semantics { heading() }, color = colors.text, fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold)
            }
            Capability.entries.forEach { capability ->
                val session = sessions.find { it.client == client && it.capability == capability }
                Socket(colors, client, capability, session, tip = session != null && session == tipFor,
                    onAsk = { lab.beginReview(client, capability); refresh() },
                    onRead = { lab.read(client, capability); refresh() },
                    onUnplug = { lab.revoke(client, capability); refresh() })
            }
        }
    }
}

internal fun resultInWords(result: DemoResult) = when (result) {
    is DemoResult.Denied -> "${result.client.label} was refused. ${result.reason.explanation}."
    is DemoResult.Allowed -> "${result.client.label} read: " + when (val payload = result.payload) {
        is DemoPayload.Device -> payload.model
        is DemoPayload.Package -> payload.name
    } + if (result.consumed) ". That was its one read." else "."
}

/** One thing a made-up app may read: an empty socket, or one with a plug in it. */
@Composable private fun Socket(colors: HelperColors, client: DemoClient, capability: Capability, session: SessionRow?, tip: Boolean,
    onAsk: () -> Unit, onRead: () -> Unit, onUnplug: () -> Unit) {
    fun said(action: String) = Modifier.semantics { contentDescription = "$action: ${client.label}, ${capability.title}" }
    Row(Modifier.fillMaxWidth().heightIn(min = if (short) 60.dp else 72.dp).drawBehind {
        val middle = size.height / 2 / 1.dp.toPx(); val end = size.height / 1.dp.toPx()
        line("M24 4V${end - 4}", colors.track, 7f, dots = true)
        if (session != null) {
            line("M24 ${middle}h14", colors.cable, 7f, dots = true)
            block(colors.cable, 60f, middle - 5, 22f, 10f, 4f)
            block(colors.cable, 36f, middle - 15, 28f, 30f, 8f)
        }
        block(if (session == null) colors.soft else colors.mint, 54f, middle - 10, 34f, 20f, 10f, line = 3.5f)
    }.padding(start = 104.dp), verticalAlignment = Alignment.CenterVertically) {
        @Composable fun Words(modifier: Modifier) = Column(modifier.semantics(mergeDescendants = true) {}) {
            Text(capability.title, color = colors.text, fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.Medium)
            Text(when {
                session == null -> "No access"
                session.once -> "One read"
                else -> HelperWords.clock(session.remainingSeconds * 1000) + " left"
            }, color = if (session == null) colors.soft else colors.cableText, fontSize = 15.sp, lineHeight = 21.sp)
        }
        @Composable fun Choices() = if (session == null) Box(said("Ask")) { SmallButton("Ask", colors.mint, onAsk) } else Row {
            TextButton(onRead, said("Read").defaultMinSize(48.dp, 48.dp), contentPadding = PaddingValues(horizontal = 6.dp)) {
                Text("Read", color = colors.mint, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
            TextButton(onUnplug, said("Unplug").then(if (tip) Modifier.tipTarget(Tip.UNPLUG, "Unplug: ${client.label}, ${capability.title}", onUnplug) else Modifier)
                .defaultMinSize(48.dp, 48.dp), contentPadding = PaddingValues(horizontal = 6.dp)) {
                Text("Unplug", color = colors.cableText, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
        if (largeWords) Column(Modifier.padding(vertical = 8.dp)) { Words(Modifier); Choices() } else { Words(Modifier.weight(1f)); Choices() }
    }
}

@Composable private fun PracticeLocked(colors: HelperColors, state: Snapshot, onUnlock: () -> Unit) {
    val possible = state.foreground && state.now >= 0 && state.lockReason != LockReason.REVIEW_LIMIT
    AppPage({ if (possible) Filled(colors, "Unlock", onUnlock) else Outlined(colors, "Unlock", enabled = false) {} }) {
        Art(270) {
            line("M-34 150h112", colors.cable, 7f, dots = true)
            line("M264 150h500", colors.cable, 7f, dots = true)
            line("M126 126v-38a45 45 0 0 1 90 0v38", colors.mint, 18f)
            block(colors.mint, 88f, 120f, 166f, 140f, 34f)
            block(colors.onMint, 154f, 176f, 34f, 20f, 10f, line = 5f)
        }
        Heading("Locked", Modifier.padding(top = 32.dp))
        Words(when (state.lockReason) {
            LockReason.CLOCK -> "This phone's clock jumped, so practice locked itself. You can unlock it when the clock is right again."
            LockReason.REVIEW_LIMIT -> "Practice reached its limit of questions. Close the app and open it again."
            else -> "Every made-up app lost its access. Nothing can ask until you unlock."
        }, colors, Modifier.padding(top = 14.dp), large = true)
    }
}

/** A made-up app asks. It looks like the real question, and says that it is practice. */
@Composable internal fun AskScreen(colors: HelperColors, review: Review, now: Long, onAllow: (Duration) -> Unit, onDeny: () -> Unit) {
    var chosen by rememberSaveable(review.id) { mutableIntStateOf(0) }
    BackHandler { onDeny() }
    Wizard(colors, {
        Outlined(colors, "Don't allow", onClick = onDeny)
        Filled(colors, "Allow") { onAllow(Duration.entries[chosen]) }
    }) {
        Art(136) {
            madeUpApp(review.client, colors.cable, 0f, 32f, 72f)
            line("M82 68h146", colors.cable, 7f, dots = true)
            block(colors.mint, 262f, 0f, 140f, 132f, 30f)
            block(colors.cable, 238f, 53f, 30f, 30f, 8f)
            block(colors.onCable, 264f, 62f, 16f, 12f, 3f)
        }
        Text("Practice", Modifier.padding(top = 24.dp), color = colors.cableText, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium)
        Heading("Let ${review.client.label} read ${review.capability.inWords}?", Modifier.padding(top = 6.dp).semantics { liveRegion = LiveRegionMode.Polite })
        Row(Modifier.padding(top = 26.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            Sign(if (review.capability == Capability.DEVICE) Signs.PHONE else Signs.APPS, colors.mint, 32.dp, 2.2f)
            Text(if (review.capability == Capability.DEVICE) "A made-up phone, not yours" else "A made-up list, not yours",
                color = colors.text, fontSize = 20.sp, lineHeight = 28.sp, fontWeight = FontWeight.Medium)
        }
        Row(Modifier.fillMaxWidth().padding(top = 40.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Access lasts", Modifier.weight(1f), color = colors.soft, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            Text(Duration.entries[chosen].title, color = colors.cableText, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        }
        TimeChoice(colors, Duration.entries.map { it.title }, chosen) { chosen = it }
        Words("No answer in ${HelperWords.length(review.expiresAt - now)} counts as no.", colors, Modifier.padding(top = 18.dp, bottom = 8.dp))
    }
}

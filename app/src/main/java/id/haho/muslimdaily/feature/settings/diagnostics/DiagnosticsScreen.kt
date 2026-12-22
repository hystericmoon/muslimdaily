package id.haho.muslimdaily.feature.settings.diagnostics

import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import id.haho.muslimdaily.core.share.ShareFiles
import id.haho.muslimdaily.feature.settings.SettingsSection
import id.haho.design.component.isLargeFontScale
import id.haho.design.glass.GlassButtonKind
import id.haho.design.glass.GlassButtonGroup
import id.haho.muslimdaily.feature.settings.row
import id.haho.design.glass.dockBottom
import id.haho.design.glass.headerTop
import android.app.usage.UsageStatsManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.text.format.DateFormat
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import id.haho.muslimdaily.BuildConfig
import id.haho.muslimdaily.R
import id.haho.muslimdaily.core.designsystem.component.AdwamExpressiveScreen
import id.haho.design.component.InfoNote
import id.haho.design.component.InfoRow
import id.haho.design.glass.GlassButton
import id.haho.design.theme.HahoTheme
import id.haho.muslimdaily.core.diagnostics.CrashLog
import id.haho.muslimdaily.core.diagnostics.ReminderLog
import id.haho.muslimdaily.core.diagnostics.WidgetLog
import id.haho.muslimdaily.core.ui.TimeFormatter
import id.haho.muslimdaily.core.ui.labelRes
import id.haho.muslimdaily.data.settings.SettingsRepository
import id.haho.muslimdaily.domain.prayer.PrayerCalculator
import id.haho.muslimdaily.notifications.Notifier
import id.haho.muslimdaily.notifications.PlannedReminder
import id.haho.muslimdaily.notifications.ReminderPlanner
import id.haho.muslimdaily.notifications.ReminderScheduler
import id.haho.muslimdaily.notifications.ReminderType
import id.haho.muslimdaily.widget.isWidgetPlaced
import kotlinx.coroutines.launch
import java.io.File
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.inject.Inject

/** Everything the screen and the feedback email show; read fresh on each resume. */
data class Diagnostics(
    val notifications: Boolean,
    val exact: Boolean,
    /** True when Android may pause the app in the background (battery optimisation on). */
    val batteryRestricted: Boolean,
    val mutedChannels: List<String>,
    val planned: List<PlannedReminder>,
    val fired: List<ReminderLog.Entry>,
    val crashes: List<File>,
    val zone: ZoneId,
    val manufacturer: String,
    /** Null when no prayer-times widget is placed. */
    val widget: WidgetDiagnostics? = null,
    /** Android's app standby bucket (API 28+), e.g. 40 = rare; null where unknown. */
    val standbyBucket: Int? = null,
)

/** When the widget last redrew and its late redraws, newest first (see [WidgetLog]). */
data class WidgetDiagnostics(val lastDrawn: Instant?, val log: List<WidgetLog.Entry>)

@HiltViewModel
class DiagnosticsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settings: SettingsRepository,
    private val calculator: PrayerCalculator,
    private val scheduler: ReminderScheduler,
    private val notifier: Notifier,
    private val clock: Clock,
) : ViewModel() {
    suspend fun load(): Diagnostics {
        val s = settings.current()
        val zone = s.location?.timeZoneId?.let { runCatching { ZoneId.of(it) }.getOrNull() } ?: ZoneId.systemDefault()
        val power = context.getSystemService(PowerManager::class.java)
        return Diagnostics(
            notifications = notifier.canPost(),
            exact = scheduler.canScheduleExact(),
            batteryRestricted = power?.isIgnoringBatteryOptimizations(context.packageName) == false,
            mutedChannels = notifier.mutedChannels(),
            planned = ReminderPlanner.plan(Instant.now(clock), s, calculator)
                .filter { it.type != ReminderType.REFRESH }
                .sortedBy { it.at },
            fired = ReminderLog.entries(context),
            crashes = CrashLog.files(context),
            zone = zone,
            manufacturer = Build.MANUFACTURER.lowercase(),
            widget = if (isWidgetPlaced(context)) WidgetDiagnostics(WidgetLog.lastDrawn(context), WidgetLog.entries(context)) else null,
            standbyBucket = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) context.getSystemService(UsageStatsManager::class.java)?.appStandbyBucket else null,
        )
    }

    fun clearCrashes(onDone: () -> Unit) {
        viewModelScope.launch {
            CrashLog.clear(context)
            onDone()
        }
    }
}

@Composable
fun DiagnosticsRoute(onBack: () -> Unit, viewModel: DiagnosticsViewModel = hiltViewModel()) {
    val context = LocalContext.current
    var state by remember { mutableStateOf<Diagnostics?>(null) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var reload by remember { mutableStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { reload++ }
    androidx.compose.runtime.LaunchedEffect(reload) { state = viewModel.load() }
    AdwamExpressiveScreen(title = stringResource(R.string.diag_title), onBack = onBack) {
        state?.let { d ->
            DiagnosticsContent(
                d = d,
                time = TimeFormatter(DateFormat.is24HourFormat(context)),
                onSend = { scope.launch { sendFeedback(context, d) } },
                onOpenNotifications = {
                    context.startActivitySafely(
                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
                    )
                },
                onOpenExact = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        context.startActivitySafely(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, "package:${context.packageName}".toUri()))
                    }
                },
                onOpenBattery = { context.startActivitySafely(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) },
                onClearCrashes = { viewModel.clearCrashes { reload++ } },
            )
        }
    }
}

@Composable
fun DiagnosticsContent(
    d: Diagnostics,
    time: TimeFormatter,
    onSend: () -> Unit = {},
    onOpenNotifications: () -> Unit = {},
    onOpenExact: () -> Unit = {},
    onOpenBattery: () -> Unit = {},
    onClearCrashes: () -> Unit = {},
) {
    val gutter = HahoTheme.dimens.screenGutter
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = headerTop(), bottom = dockBottom() + HahoTheme.spacing.xxl)) {
        item {
            SettingsSection(null, Modifier.padding(top = HahoTheme.spacing.md)) {
                row {
                    Column(Modifier.fillMaxWidth().padding(HahoTheme.spacing.lg), verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.md)) {
                        InfoNote(stringResource(R.string.diag_intro), icon = R.drawable.ic_lock)
                        GlassButtonGroup(vertical = isLargeFontScale(), fill = true, kind = GlassButtonKind.Filled) { item(onSend) { Text(stringResource(R.string.diag_send)) } }
                    }
                }
            }
        }
        item {
            SettingsSection(stringResource(R.string.diag_permissions)) {
                // Failing items first, so the problem is the first thing the reader sees.
                buildList {
                    add(PermissionItem(R.string.diag_notifications, d.notifications, onOpenNotifications))
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) add(PermissionItem(R.string.diag_exact, d.exact, onOpenExact))
                    add(PermissionItem(R.string.diag_battery, !d.batteryRestricted, onOpenBattery, R.string.diag_battery_free, R.string.diag_battery_restricted))
                }.sortedBy { it.ok }.forEach { item -> row { StatusRow(item) } }
                if (d.mutedChannels.isNotEmpty()) {
                    row {
                        InfoNote(stringResource(R.string.diag_muted, d.mutedChannels.joinToString()), Modifier.padding(horizontal = gutter, vertical = HahoTheme.spacing.sm))
                    }
                }
                oemHint(d.manufacturer)?.let { brand ->
                    row {
                        val context = LocalContext.current
                        Column(
                            Modifier.fillMaxWidth().padding(horizontal = gutter, vertical = HahoTheme.spacing.sm),
                            verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.md),
                        ) {
                            InfoNote(stringResource(R.string.diag_oem))
                            // Full-width, like the send button above: a lone pill in the corner looked stray.
                            GlassButtonGroup(vertical = isLargeFontScale(), fill = true, kind = GlassButtonKind.Outlined) {
                                item({ context.startActivitySafely(Intent(Intent.ACTION_VIEW, "https://dontkillmyapp.com/$brand".toUri())) }) {
                                    Text(stringResource(R.string.diag_oem_guide))
                                }
                            }
                        }
                    }
                }
            }
        }
        item {
            SettingsSection(stringResource(R.string.diag_next)) {
                if (d.planned.isEmpty()) {
                    row { InfoRow(stringResource(R.string.diag_none_planned)) }
                } else {
                    d.planned.take(8).forEach { p ->
                        row { InfoRow(typeLabel(p.type), summary = dateTime(p.at, d.zone, time)) }
                    }
                }
            }
        }
        item {
            SettingsSection(stringResource(R.string.diag_recent)) {
                if (d.fired.isEmpty()) {
                    row { InfoRow(stringResource(R.string.diag_none_fired)) }
                } else {
                    d.fired.take(10).forEach { e ->
                        row {
                            val type = runCatching { ReminderType.valueOf(e.type) }.getOrNull()
                            InfoRow(
                                title = type?.let { typeLabel(it) } ?: e.type,
                                summary = stringResource(R.string.diag_fired_at, dateTime(e.due, d.zone, time), lateLabel(e.late)),
                            )
                        }
                    }
                }
            }
        }
        d.widget?.let { w ->
            item { WidgetGroup(w, d.zone, time) }
        }
        item {
            SettingsSection(stringResource(R.string.diag_crashes)) {
                row {
                    InfoRow(
                        if (d.crashes.isEmpty()) stringResource(R.string.diag_no_crashes) else stringResource(R.string.diag_crash_count, d.crashes.size),
                        summary = d.crashes.firstOrNull()?.let { stringResource(R.string.diag_crash_latest, dateTime(Instant.ofEpochMilli(it.name.removePrefix("crash-").removeSuffix(".txt").toLongOrNull() ?: 0), d.zone, time)) },
                    )
                }
                if (d.crashes.isNotEmpty()) {
                    row {
                        Box(Modifier.fillMaxWidth().padding(horizontal = gutter, vertical = HahoTheme.spacing.sm)) {
                            GlassButtonGroup(vertical = isLargeFontScale(), fill = true, kind = GlassButtonKind.Outlined) {
                                item(onClearCrashes) { Text(stringResource(R.string.diag_clear_crashes)) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WidgetGroup(w: WidgetDiagnostics, zone: ZoneId, time: TimeFormatter) {
    SettingsSection(stringResource(R.string.diag_widget)) {
        row {
            InfoRow(
                stringResource(R.string.diag_widget_drawn),
                summary = w.lastDrawn?.let { dateTime(it, zone, time) } ?: stringResource(R.string.diag_widget_never),
            )
        }
        val prayer = w.log.filter { it.kind == WidgetLog.Kind.PRAYER }
        if (prayer.isEmpty()) {
            row { InfoRow(stringResource(R.string.diag_widget_prayer), summary = stringResource(R.string.diag_widget_none)) }
        } else {
            prayer.take(5).forEach { e ->
                row { InfoRow(stringResource(R.string.diag_widget_prayer), summary = stringResource(R.string.diag_fired_at, dateTime(e.due, zone, time), lateLabel(e.late))) }
            }
        }
        w.log.filter { it.kind == WidgetLog.Kind.TICK }.take(3).forEach { e ->
            row { InfoRow(stringResource(R.string.diag_widget_gap), summary = stringResource(R.string.diag_widget_gap_span, dateTime(e.due, zone, time), time.format(e.fired, zone))) }
        }
        row {
            InfoNote(stringResource(R.string.diag_widget_note), Modifier.padding(horizontal = HahoTheme.dimens.screenGutter, vertical = HahoTheme.spacing.sm))
        }
    }
}

private data class PermissionItem(
    @StringRes val title: Int,
    val ok: Boolean,
    val onOpen: () -> Unit,
    @StringRes val okText: Int = R.string.diag_allowed,
    @StringRes val badText: Int = R.string.diag_not_allowed,
)

/** A failing item gets the error colour and a block icon, not only different words. */
@Composable
private fun StatusRow(item: PermissionItem) {
    val colors = MaterialTheme.colorScheme
    val wasl = HahoTheme.wasl
    val textColor = if (item.ok) colors.onSurfaceVariant else wasl.onWarnContainer
    Column(Modifier.fillMaxWidth().then(if (item.ok) Modifier else Modifier.background(wasl.warnContainer))) {
        ListItem(
            headlineContent = { Text(stringResource(item.title), color = if (item.ok) colors.onSurface else wasl.onWarnContainer) },
            supportingContent = { Text(stringResource(if (item.ok) item.okText else item.badText), color = textColor) },
            leadingContent = {
                Icon(painterResource(if (item.ok) R.drawable.ic_check else R.drawable.ic_block), null, tint = textColor)
            },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        )
        if (!item.ok) {
            Box(Modifier.fillMaxWidth().padding(start = HahoTheme.dimens.screenGutter, end = HahoTheme.dimens.screenGutter, bottom = HahoTheme.spacing.md)) {
                GlassButtonGroup(vertical = isLargeFontScale(), fill = true, kind = GlassButtonKind.Outlined) {
                    item(item.onOpen) { Text(stringResource(R.string.diag_open_settings)) }
                }
            }
        }
    }
}

@Composable
private fun typeLabel(type: ReminderType): String = typeLabel(LocalContext.current, type)

private fun typeLabel(context: Context, type: ReminderType): String = type.prayer?.let { context.getString(R.string.diag_type_adhan, context.getString(it.labelRes())) }
    ?: context.getString(
        when (type) {
            ReminderType.MORNING_ADHKAR -> R.string.diag_type_morning
            ReminderType.EVENING_ADHKAR -> R.string.diag_type_evening
            ReminderType.BEFORE_SLEEP -> R.string.diag_type_sleep
            ReminderType.FRIDAY -> R.string.diag_type_friday
            ReminderType.REVIEW -> R.string.diag_type_review
            ReminderType.PRE_PRAYER -> R.string.diag_type_pre_prayer
            ReminderType.FASTING -> R.string.diag_type_fasting
            ReminderType.ISLAMIC_DATE -> R.string.diag_type_islamic
            ReminderType.SUHUR -> R.string.reminders_suhur_title
            ReminderType.IFTAR -> R.string.reminders_iftar_title
            else -> R.string.diag_type_other
        },
    )

private val DayFormat get() = DateTimeFormatter.ofPattern("EEE d MMM", id.haho.muslimdaily.core.ui.AppLocale)

private fun dateTime(at: Instant, zone: ZoneId, time: TimeFormatter) = "${DayFormat.format(at.atZone(zone))}, ${time.format(at, zone)}"

@Composable
private fun lateLabel(late: Duration): String {
    val minutes = late.toMinutes()
    return if (minutes < 1) stringResource(R.string.diag_on_time) else stringResource(R.string.diag_late, minutes)
}

/** Brands whose battery managers are known to stop background alarms (dontkillmyapp.com). */
private fun oemHint(manufacturer: String): String? = when {
    manufacturer in setOf("xiaomi", "redmi", "poco") -> "xiaomi"
    manufacturer in setOf("oppo", "realme", "oneplus") -> manufacturer
    manufacturer == "vivo" -> "vivo"
    manufacturer == "huawei" || manufacturer == "honor" -> manufacturer
    manufacturer == "samsung" -> "samsung"
    manufacturer == "infinix" || manufacturer == "tecno" -> "transsion"
    else -> null
}

private fun Context.startActivitySafely(intent: Intent) {
    try {
        startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: ActivityNotFoundException) {
        startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

/** The diagnostics as plain text for the feedback email. */
fun diagnosticsText(context: Context, d: Diagnostics): String {
    val time = TimeFormatter(true)
    fun dt(at: Instant) = "${DateTimeFormatter.ofPattern("yyyy-MM-dd").format(at.atZone(d.zone))} ${time.format(at, d.zone)}"
    return buildString {
        appendLine("App: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
        appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
        appendLine("Notifications: ${d.notifications}; exact alarms: ${d.exact}; battery restricted: ${d.batteryRestricted}")
        if (d.mutedChannels.isNotEmpty()) appendLine("Muted channels: ${d.mutedChannels.joinToString()}")
        appendLine("Zone: ${d.zone}")
        appendLine()
        appendLine("Next reminders:")
        d.planned.take(8).forEach { appendLine("  ${it.type}  ${dt(it.at)}") }
        appendLine("Recently fired (due → late):")
        d.fired.take(15).forEach { appendLine("  ${it.type}  ${dt(it.due)}  +${it.late.seconds}s  exact=${it.exact}") }
        d.standbyBucket?.let { appendLine("Standby bucket: $it") }
        d.widget?.let { w ->
            appendLine("Widget last drawn: ${w.lastDrawn?.let { dt(it) } ?: "never"}")
            appendLine("Widget redraws (due → late):")
            w.log.take(15).forEach { appendLine("  ${it.kind}  ${dt(it.due)}  +${it.late.seconds}s") }
        }
        appendLine("Crash reports: ${d.crashes.size}")
    }
}

/**
 * Opens the email app with a short template for the tester, the diagnostics, and the saved
 * crash reports attached. The user sees everything before sending; the app sends nothing.
 */
suspend fun sendFeedback(context: Context, d: Diagnostics) {
    val attachments = withContext(Dispatchers.IO) {
        val export = ShareFiles.exportDir(context)
        d.crashes.map { f ->
            val copy = File(export, f.name).apply { writeText(f.readText()) }
            ShareFiles.uriFor(context, copy)
        }
    }
    val body = context.getString(R.string.diag_email_template) + "\n\n---\n" + diagnosticsText(context, d)
    val intent = Intent(if (attachments.size > 1) Intent.ACTION_SEND_MULTIPLE else Intent.ACTION_SEND).apply {
        type = "text/plain"
        if (BuildConfig.REPORT_EMAIL.isNotBlank()) putExtra(Intent.EXTRA_EMAIL, arrayOf(BuildConfig.REPORT_EMAIL))
        putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.diag_email_subject, BuildConfig.VERSION_NAME))
        putExtra(Intent.EXTRA_TEXT, body)
        when (attachments.size) {
            0 -> Unit
            1 -> putExtra(Intent.EXTRA_STREAM, attachments.first())
            else -> putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList<Uri>(attachments))
        }
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        // Only email apps, not every app that accepts text.
        selector = Intent(Intent.ACTION_SENDTO, "mailto:".toUri())
    }
    try {
        // Straight to the email apps: the share sheet ignores the mailto selector on newer Android and
        // showed "No apps can perform this action" on the owner's A55 (9 Dec 2026).
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, R.string.report_no_email_app, Toast.LENGTH_LONG).show()
    }
}

package com.mhbaji.stikenyong.features.control

import android.bluetooth.BluetoothManager
import android.net.ConnectivityManager
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.net.Uri
import android.widget.Toast
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import com.mhbaji.stikenyong.BuildConfig
import com.mhbaji.stikenyong.R
import com.mhbaji.stikenyong.core.protocol.Action
import com.mhbaji.stikenyong.core.protocol.AxisMapping
import com.mhbaji.stikenyong.core.transport.ConnectionFailure
import com.mhbaji.stikenyong.core.transport.ConnectionStatus
import com.mhbaji.stikenyong.data.profiles.Background
import com.mhbaji.stikenyong.data.profiles.BackgroundKind
import com.mhbaji.stikenyong.data.profiles.BackgroundStorage
import com.mhbaji.stikenyong.data.profiles.ControlId
import com.mhbaji.stikenyong.data.profiles.ControlLayout
import com.mhbaji.stikenyong.data.profiles.FileProfileStore
import com.mhbaji.stikenyong.data.profiles.ProfileRepository
import com.mhbaji.stikenyong.data.profiles.ThemeMode
import com.mhbaji.stikenyong.data.settings.ConnectionSettings
import com.mhbaji.stikenyong.data.settings.ConnectionType
import com.mhbaji.stikenyong.features.ads.AdContext
import com.mhbaji.stikenyong.features.ads.AdGate
import com.mhbaji.stikenyong.features.ads.AdMobAdsController
import com.mhbaji.stikenyong.features.ads.AdUnits
import com.mhbaji.stikenyong.features.ads.AdsController
import com.mhbaji.stikenyong.features.ads.BannerSlot
import com.mhbaji.stikenyong.features.ads.NoOpAdsController
import com.mhbaji.stikenyong.features.ads.RewardState
import com.mhbaji.stikenyong.features.ads.SessionCard
import com.mhbaji.stikenyong.features.ads.SessionSummary
import com.mhbaji.stikenyong.features.ads.SharedPrefsRewardStore
import com.mhbaji.stikenyong.features.ads.UnlockGalleryDialog
import com.mhbaji.stikenyong.features.editor.DiscardChangesDialog
import com.mhbaji.stikenyong.features.editor.ProfilePickerDialog
import com.mhbaji.stikenyong.features.editor.SettingsDialog
import com.mhbaji.stikenyong.ui.StikeNyongTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Main control screen. Left: steering. Right: gas (up) and brake (down). Three custom buttons.
 * Where each control sits, the theme and the background all come from the active profile.
 *
 * Settings only change through Edit, then Save (or Cancel to throw the changes away).
 * While editing, the controls are locked and send nothing; drag a control to move it and
 * drag the dot in its corner to resize it.
 */
@Composable
fun HomeScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val repository = remember { ProfileRepository(FileProfileStore(context.filesDir)) }
    val backgrounds = remember { BackgroundStorage(context) }
    val profiles by repository.state.collectAsState()
    val active = profiles.active

    val session = remember {
        ControlSession(
            scope = scope,
            connectivityManager = context.getSystemService(ConnectivityManager::class.java),
            bluetoothAdapter = context.getSystemService(BluetoothManager::class.java)?.adapter,
        )
    }
    val status by session.status.collectAsState()
    val log by session.log.lines.collectAsState()
    val state by session.state.collectAsState()
    val failure by session.failure.collectAsState()

    // Ads: only ever allowed while no car is connected (see AdGate).
    val ads: AdsController = remember {
        if (BuildConfig.ADS_ENABLED) AdMobAdsController(context) else NoOpAdsController()
    }
    val adGate = remember { AdGate(now = SystemClock::elapsedRealtime) }
    val screenHeightDp = LocalConfiguration.current.screenHeightDp
    val cardFits = screenHeightDp >= 420
    val adContext = AdContext(editing = false, consentReady = true)

    var steeringAxis by remember { mutableFloatStateOf(0f) }
    var throttleAxis by remember { mutableFloatStateOf(0f) }

    var editing by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf(active) }
    val appLanguage = remember { currentLanguage() }
    var draftLanguage by remember { mutableStateOf(appLanguage) }
    var showSettings by remember { mutableStateOf(false) }
    var layoutMode by remember { mutableStateOf(false) }
    var pictureMode by remember { mutableStateOf(false) }
    var showProfiles by remember { mutableStateOf(false) }
    var showLog by remember { mutableStateOf(false) }
    var confirmDiscard by remember { mutableStateOf(false) }
    var showConnectionNotice by remember { mutableStateOf(false) }

    val busy = status == ConnectionStatus.CONNECTED || status == ConnectionStatus.CONNECTING
    val shown = if (editing) draft else active
    val canSave = draft.commands.isValid && draft.name.isNotBlank()
    val hasChanges = draft != active || draftLanguage != appLanguage

    // Gallery pictures are free when ads are off; otherwise one rewarded ad unlocks them for 24 hours.
    val rewardState = remember { RewardState(SharedPrefsRewardStore(context)) }
    var galleryRemainingMs by remember { mutableLongStateOf(rewardState.galleryRemainingMs()) }
    var galleryUnlocked by remember { mutableStateOf(!BuildConfig.ADS_ENABLED || galleryRemainingMs > 0) }
    var showUnlock by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) {
            galleryRemainingMs = rewardState.galleryRemainingMs()
            galleryUnlocked = !BuildConfig.ADS_ENABLED || galleryRemainingMs > 0
            delay(30_000)
        }
    }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val name = withContext(Dispatchers.IO) { backgrounds.import(uri) }
                if (name != null) {
                    draft = draft.copy(background = draft.background.copy(kind = BackgroundKind.IMAGE, image = name))
                } else {
                    Toast.makeText(context, R.string.picture_failed, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    fun launchImagePicker() {
        imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    fun removeUnusedBackgrounds() {
        val inUse = repository.state.value.profiles.map { it.background.image }.toSet()
        scope.launch(Dispatchers.IO) { backgrounds.cleanup(inUse) }
    }

    // The saved profile decides what is sent: characters, terminator, mode and interval.
    LaunchedEffect(active) { session.applyProfile(active) }

    // Whenever the link is not connected, the joysticks go back to the centre.
    LaunchedEffect(status) {
        if (status != ConnectionStatus.CONNECTED) {
            steeringAxis = 0f
            throttleAxis = 0f
        }
    }

    // The summary card: only after the user disconnects by tapping the button, and never while a link is open.
    var sessionSummary by remember { mutableStateOf<SessionSummary?>(null) }
    var connectedSince by remember { mutableLongStateOf(0L) }
    LaunchedEffect(status) {
        adGate.onStatus(status)
        if (adGate.canLoadAds(adContext)) ads.start() else ads.pause()
        when (status) {
            ConnectionStatus.CONNECTED -> connectedSince = SystemClock.elapsedRealtime()
            ConnectionStatus.DISCONNECTED -> {
                if (BuildConfig.ADS_ENABLED && BuildConfig.ADS_CARD_ENABLED && connectedSince > 0 &&
                    adGate.canShowCard(adContext.copy(roomForCard = cardFits))
                ) {
                    sessionSummary = SessionSummary(
                        durationMs = SystemClock.elapsedRealtime() - connectedSince,
                        commandsSent = session.log.total,
                    )
                    adGate.onCardShown()
                }
                connectedSince = 0L
            }
            else -> sessionSummary = null
        }
    }

    // Keep the screen awake while connected: a screen that times out would drop the controls.
    val view = LocalView.current
    DisposableEffect(status == ConnectionStatus.CONNECTED) {
        view.keepScreenOn = status == ConnectionStatus.CONNECTED
        onDispose { view.keepScreenOn = false }
    }

    // Tidy up pictures left over from earlier edits.
    LaunchedEffect(Unit) { removeUnusedBackgrounds() }

    // Safety: leaving the app releases everything and sends the neutral characters.
    val lifecycleOwner = context as? LifecycleOwner
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                steeringAxis = 0f
                throttleAxis = 0f
                session.releaseControls()
            }
        }
        lifecycleOwner?.lifecycle?.addObserver(observer)
        onDispose { lifecycleOwner?.lifecycle?.removeObserver(observer) }
    }

    fun startEdit() {
        steeringAxis = 0f
        throttleAxis = 0f
        session.releaseControls()
        draft = active
        draftLanguage = appLanguage
        editing = true
        layoutMode = false
        pictureMode = false
    }

    fun finishEdit() {
        editing = false
        layoutMode = false
        pictureMode = false
        showSettings = false
        confirmDiscard = false
        removeUnusedBackgrounds()
    }

    fun saveEdit() {
        if (!canSave || !repository.update(draft)) return
        val newLanguage = draftLanguage
        finishEdit()
        // Changing the language restarts the screen, so do it last, after everything is saved.
        if (newLanguage != appLanguage) {
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(newLanguage))
        }
    }

    fun cancelEdit() {
        if (hasChanges) confirmDiscard = true else finishEdit()
    }

    BackHandler(enabled = editing) { cancelEdit() }

    val galleryNote: String? = when {
        !BuildConfig.ADS_ENABLED -> null
        galleryUnlocked -> {
            val minutes = (galleryRemainingMs / 60_000).toInt()
            stringResource(R.string.gallery_unlocked_left, minutes / 60, minutes % 60)
        }
        else -> stringResource(R.string.gallery_locked_note)
    }

    // Decided once each time Settings opens, so the panel never changes height while it is open.
    val showBanner = remember(showSettings) {
        showSettings && BuildConfig.ADS_ENABLED && adGate.canShowBanner(adContext)
    }

    StikeNyongTheme(darkTheme = shown.theme == ThemeMode.DARK) {
        if (showUnlock) {
            val activity = context.findActivity()
            UnlockGalleryDialog(
                canShowAd = status == ConnectionStatus.DISCONNECTED || status == ConnectionStatus.FAILED,
                onWatchAd = { onUnavailable ->
                    if (activity == null) {
                        onUnavailable()
                    } else {
                        ads.showRewarded(
                            activity = activity,
                            onRewarded = {
                                rewardState.grantGallery()
                                galleryRemainingMs = rewardState.galleryRemainingMs()
                                galleryUnlocked = true
                                showUnlock = false
                                launchImagePicker()
                            },
                            onUnavailable = onUnavailable,
                        )
                    }
                },
                onDismiss = { showUnlock = false },
            )
        }

        if (confirmDiscard) {
            DiscardChangesDialog(
                onDiscard = ::finishEdit,
                onKeepEditing = { confirmDiscard = false },
            )
        }

        if (showProfiles && !editing) {
            ProfilePickerDialog(
                profiles = profiles.profiles,
                activeId = profiles.activeId,
                onSelect = {
                    if (busy) session.disconnect()
                    repository.select(it)
                    showProfiles = false
                },
                onNew = {
                    if (busy) session.disconnect()
                    repository.create()
                    showProfiles = false
                },
                onDuplicate = {
                    if (busy) session.disconnect()
                    repository.duplicate(profiles.activeId)
                    showProfiles = false
                },
                onDelete = {
                    if (busy) session.disconnect()
                    repository.delete(profiles.activeId)
                    removeUnusedBackgrounds()
                    showProfiles = false
                },
                onDismiss = { showProfiles = false },
            )
        }

        if (showLog) {
            SendLogDialog(lines = log, onClose = { showLog = false })
        }

        if (showConnectionNotice) {
            AlertDialog(
                onDismissRequest = { showConnectionNotice = false },
                title = { Text(stringResource(R.string.connection_incomplete_title)) },
                text = { Text(stringResource(R.string.connection_incomplete_message)) },
                confirmButton = {
                    TextButton(onClick = { showConnectionNotice = false }) { Text(stringResource(R.string.done)) }
                },
            )
        }

        val connectionSummary = connectionSummary(active.connection)
        val background = if (shown.background.kind == BackgroundKind.IMAGE && !galleryUnlocked) {
            shown.background.copy(kind = BackgroundKind.NONE)
        } else {
            shown.background
        }
        val contentColor = when (background.kind) {
            BackgroundKind.COLOR -> if (Color(background.color).luminance() > 0.5f) Color.Black else Color.White
            BackgroundKind.IMAGE -> Color.White
            BackgroundKind.NONE -> MaterialTheme.colorScheme.onBackground
        }

        Box(Modifier.fillMaxSize()) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background,
                contentColor = contentColor,
            ) {
                BackgroundLayer(background, backgrounds)

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .safeDrawingPadding()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        StatusIndicator(status, connectionSummary, failure, Modifier.weight(4f, fill = false))
                        Button(
                            enabled = !editing,
                            onClick = {
                                if (busy) {
                                    adGate.onUserDisconnect()
                                    session.disconnect()
                                } else {
                                    val config = active.connection.toConfig()
                                    if (config == null) showConnectionNotice = true else session.connect(config)
                                }
                            },
                        ) {
                            Text(stringResource(if (busy) R.string.disconnect else R.string.connect))
                        }

                        Spacer(Modifier.weight(1f))

                        if (editing) {
                            TextButton(onClick = ::cancelEdit) { Text(stringResource(R.string.cancel)) }
                            Button(onClick = ::saveEdit, enabled = canSave) { Text(stringResource(R.string.save)) }
                        } else {
                            TextButton(onClick = { showLog = true }) { Text(stringResource(R.string.log_button)) }
                            AssistChip(
                                onClick = { showProfiles = true },
                                label = { Text(active.name) },
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                layoutMode = false
                                pictureMode = false
                                showSettings = true
                            },
                        ) { Text(stringResource(R.string.settings)) }
                    }

                    if (editing && layoutMode) {
                        Text(stringResource(R.string.edit_hint), style = MaterialTheme.typography.bodySmall)
                    }

                    ControlArea(
                        layout = shown.layout,
                        editing = editing && layoutMode,
                        onLayoutChange = { change -> draft = draft.copy(layout = change(draft.layout)) },
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        steering = {
                            AxisJoystick(
                                orientation = JoystickOrientation.HORIZONTAL,
                                value = steeringAxis,
                                onValueChange = {
                                    steeringAxis = it
                                    session.setSteering(AxisMapping.steering(it))
                                },
                                startLabel = stringResource(R.string.action_left),
                                endLabel = stringResource(R.string.action_right),
                                enabled = !editing,
                                modifier = Modifier.fillMaxSize(),
                            )
                        },
                        throttle = {
                            AxisJoystick(
                                orientation = JoystickOrientation.VERTICAL,
                                value = throttleAxis,
                                onValueChange = {
                                    throttleAxis = it
                                    session.setThrottle(AxisMapping.throttle(it))
                                },
                                startLabel = stringResource(R.string.action_gas),
                                endLabel = stringResource(R.string.action_brake),
                                enabled = !editing,
                                modifier = Modifier.fillMaxSize(),
                            )
                        },
                        button = { index ->
                            val action = listOf(Action.BUTTON_1, Action.BUTTON_2, Action.BUTTON_3)[index]
                            val custom = shown.buttonLabels.getOrNull(index).orEmpty()
                            HoldButton(
                                label = custom.ifBlank { stringResource(R.string.action_button, index + 1) },
                                pressed = action in state.pressedButtons,
                                onChange = { session.setButton(action, it) },
                                enabled = !editing,
                                modifier = Modifier.fillMaxSize(),
                            )
                        },
                    )
                }
            }
            if (showSettings) {
                SettingsDialog(
                    draft = shown,
                    onChange = { draft = it },
                    language = if (editing) draftLanguage else appLanguage,
                    onLanguageChange = { draftLanguage = it },
                    onPickImage = { if (galleryUnlocked) launchImagePicker() else showUnlock = true },
                    galleryLocked = !galleryUnlocked,
                    galleryNote = galleryNote,
                    editing = editing,
                    canSave = canSave,
                    onEdit = ::startEdit,
                    onSave = ::saveEdit,
                    onCancel = ::cancelEdit,
                    onEditLayout = {
                        showSettings = false
                        layoutMode = true
                    },
                    onAdjustPicture = {
                        showSettings = false
                        pictureMode = true
                    },
                    onClose = { if (editing) cancelEdit() else showSettings = false },
                    bannerSlot = if (showBanner) ({ BannerSlot(AdUnits.SETTINGS_BANNER) }) else null,
                )
            }
            if (editing && pictureMode) {
                PictureAdjustOverlay(
                    background = draft.background,
                    onChange = { draft = draft.copy(background = it) },
                    onDone = {
                        pictureMode = false
                        showSettings = true
                    },
                )
            }
            sessionSummary?.let { SessionCard(it, onClose = { sessionSummary = null }) }

        }
    }
}

/** Lays the five controls out inside the free space, each at its saved place. */
@Composable
private fun ControlArea(
    layout: ControlLayout,
    editing: Boolean,
    onLayoutChange: ((ControlLayout) -> ControlLayout) -> Unit,
    steering: @Composable () -> Unit,
    throttle: @Composable () -> Unit,
    button: @Composable (index: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier) {
        val areaWidth = constraints.maxWidth.toFloat()
        val areaHeight = constraints.maxHeight.toFloat()

        ControlId.entries.forEach { id ->
            PlacedControl(
                layout = layout[id],
                areaWidth = areaWidth,
                areaHeight = areaHeight,
                editing = editing,
                onMove = { dx, dy -> onLayoutChange { it.moved(id, dx, dy) } },
                onResize = { dw, dh -> onLayoutChange { it.resized(id, dw, dh) } },
            ) {
                when (id) {
                    ControlId.STEERING -> steering()
                    ControlId.THROTTLE -> throttle()
                    ControlId.BUTTON_1 -> button(0)
                    ControlId.BUTTON_2 -> button(1)
                    ControlId.BUTTON_3 -> button(2)
                }
            }
        }
    }
}

/** A colour or a picture behind everything. A picture gets a dark veil so the controls stay readable. */
@Composable
private fun BackgroundLayer(background: Background, storage: BackgroundStorage) {
    when (background.kind) {
        BackgroundKind.NONE -> Unit

        BackgroundKind.COLOR -> Box(Modifier.fillMaxSize().background(Color(background.color)))

        BackgroundKind.IMAGE -> {
            val bitmap by produceState<ImageBitmap?>(initialValue = null, background.image) {
                value = withContext(Dispatchers.IO) { storage.load(background.image)?.asImageBitmap() }
            }
            bitmap?.let {
                Box(Modifier.fillMaxSize().clipToBounds()) {
                    Image(
                        bitmap = it,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().graphicsLayer {
                            scaleX = background.scale
                            scaleY = background.scale
                            translationX = background.offsetX * size.width
                            translationY = background.offsetY * size.height
                        },
                    )
                }
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f)))
            }
        }
    }
}

/** The activity behind a Compose context, or null. */
private fun Context.findActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}

/** "en" or "id": the language the app is showing now. */
private fun currentLanguage(): String {
    val locales = AppCompatDelegate.getApplicationLocales()
    val code = if (locales.isEmpty) "" else locales[0]?.language.orEmpty()
    return if (code == "id" || code == "in") "id" else "en"
}

private fun failureText(failure: ConnectionFailure): Int = when (failure) {
    ConnectionFailure.NO_WIFI -> R.string.failure_no_wifi
    ConnectionFailure.HOST_NOT_FOUND -> R.string.failure_host_not_found
    ConnectionFailure.TIMEOUT -> R.string.failure_timeout
    ConnectionFailure.REFUSED -> R.string.failure_refused
    ConnectionFailure.UNREACHABLE -> R.string.failure_unreachable
    ConnectionFailure.NO_BLUETOOTH -> R.string.failure_no_bluetooth
    ConnectionFailure.BLUETOOTH_OFF -> R.string.failure_bluetooth_off
    ConnectionFailure.BLUETOOTH_PERMISSION -> R.string.failure_bluetooth_permission
    ConnectionFailure.BLUETOOTH_CONNECT -> R.string.failure_bluetooth_connect
    ConnectionFailure.LINK_LOST -> R.string.failure_link_lost
    ConnectionFailure.UNKNOWN -> R.string.failure_unknown
}

/** One line saying how this profile connects and to what: "Wi-Fi · 192.168.4.1:8888 (TCP)" or "Bluetooth · HC-05". */
@Composable
private fun connectionSummary(settings: ConnectionSettings): String = when (settings.type) {
    ConnectionType.WIFI -> stringResource(
        R.string.indicator_wifi,
        settings.host.ifBlank { "?" },
        settings.port.ifBlank { "?" },
        stringResource(if (settings.udp) R.string.protocol_udp else R.string.protocol_tcp),
    )
    ConnectionType.BLUETOOTH ->
        if (settings.btAddress.isBlank()) {
            stringResource(R.string.indicator_bt_none)
        } else {
            stringResource(R.string.indicator_bt, settings.btName.ifBlank { settings.btAddress })
        }
    ConnectionType.TEST -> stringResource(R.string.indicator_test)
}

@Composable
private fun StatusIndicator(
    status: ConnectionStatus,
    summary: String,
    failure: ConnectionFailure?,
    modifier: Modifier = Modifier,
) {
    val (color, labelRes) = when (status) {
        ConnectionStatus.CONNECTED -> Color(0xFF4CAF50) to R.string.status_connected
        ConnectionStatus.CONNECTING -> Color(0xFFFFC107) to R.string.status_connecting
        ConnectionStatus.FAILED -> Color(0xFFF44336) to R.string.status_failed
        ConnectionStatus.DISCONNECTED -> MaterialTheme.colorScheme.outline to R.string.status_disconnected
    }
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(modifier = Modifier.size(14.dp).clip(CircleShape).background(color))
        Column {
            Text(stringResource(labelRes), maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (status == ConnectionStatus.FAILED && failure != null) {
                Text(
                    text = stringResource(failureText(failure)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            } else {
                Text(summary, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

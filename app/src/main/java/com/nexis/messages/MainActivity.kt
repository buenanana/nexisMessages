package com.nexis.messages

import android.os.Bundle
import android.Manifest
import android.app.Activity
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.net.Uri
import android.graphics.BitmapFactory
import android.telephony.SmsManager
import android.telephony.SmsMessage
import android.provider.Telephony
import android.provider.ContactsContract
import com.klinker.android.send_message.Message as MmsMessage
import com.klinker.android.send_message.Settings as MmsSettings
import com.klinker.android.send_message.Transaction as MmsTransaction
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import com.nexis.messages.ui.theme.NexisMessagesTheme
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val WRITE_SMS_PERMISSION = "android.permission.WRITE_SMS"

@Composable
private fun Icon(
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier.size(24.dp),
    tint: Color = Color.Unspecified
) {
    val useWhiteAsset = if (tint == Color.Unspecified) {
        isSystemInDarkTheme()
    } else {
        tint.red > 0.5f
    }
    if (imageVector == Icons.Default.MoreHoriz) {
        val dotColor = if (tint == Color.Unspecified) {
            MaterialTheme.colorScheme.onSurface
        } else {
            tint
        }
        Row(
            modifier = modifier,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(3) {
                Box(
                    modifier = Modifier
                        .size(3.dp)
                        .background(dotColor, CircleShape)
                )
            }
        }
    } else {
        val resourceId = when {
            imageVector == Icons.Default.Add ->
                if (useWhiteAsset) R.drawable.wp_add_dark else R.drawable.wp_add_light
            imageVector == Icons.Default.Search ->
                if (useWhiteAsset) R.drawable.wp_search_dark else R.drawable.wp_search_light
            imageVector == Icons.Default.CheckBox ->
                if (useWhiteAsset) R.drawable.wp_check_dark else R.drawable.wp_check_light
            imageVector == Icons.Default.ChatBubbleOutline ->
                if (useWhiteAsset) R.drawable.wp_message_dark else R.drawable.wp_message_light
            imageVector == Icons.Default.Send ->
                if (useWhiteAsset) R.drawable.wp_send_dark else R.drawable.wp_send_light
            imageVector == Icons.Default.AttachFile ->
                if (useWhiteAsset) R.drawable.wp_paperclip_dark else R.drawable.wp_paperclip_light
            imageVector == Icons.Default.Mic ->
                if (useWhiteAsset) R.drawable.wp_microphone_dark else R.drawable.wp_microphone_light
            imageVector == Icons.Default.Image ->
                if (useWhiteAsset) R.drawable.wp_image_dark else R.drawable.wp_image_light
            imageVector == Icons.Default.ArrowBack ->
                if (useWhiteAsset) R.drawable.wp_back_dark else R.drawable.wp_back_light
            else -> R.drawable.wp_message_light
        }
        Image(
            painter = painterResource(resourceId),
            contentDescription = contentDescription,
            modifier = modifier.alpha(if (tint == Color.Unspecified) 1f else tint.alpha)
        )
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            NexisMessagesTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    MessagesApp()
                }
            }
        }
    }
}

@Composable
private fun MessagesApp() {
    val context = LocalContext.current
    var hasSmsPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED &&
                ContextCompat.checkSelfPermission(context, WRITE_SMS_PERMISSION) == PackageManager.PERMISSION_GRANTED
        )
    }
    var smsConversations by remember { mutableStateOf<List<ConversationPreview>>(emptyList()) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { results ->
        hasSmsPermission =
            results[Manifest.permission.READ_SMS] == true &&
                results[WRITE_SMS_PERMISSION] == true
        if (hasSmsPermission) smsConversations = loadSmsConversations(context)
    }
    LaunchedEffect(hasSmsPermission) {
        if (hasSmsPermission) smsConversations = loadSmsConversations(context)
    }
    DisposableEffect(context, hasSmsPermission) {
        if (!hasSmsPermission) return@DisposableEffect onDispose { }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                smsConversations = loadSmsConversations(context)
            }
        }
        ContextCompat.registerReceiver(
            context,
            receiver,
            IntentFilter(ACTION_SMS_DATABASE_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                smsConversations = loadSmsConversations(context)
            }
        }
        context.contentResolver.registerContentObserver(Telephony.Sms.CONTENT_URI, true, observer)
        context.contentResolver.registerContentObserver(Telephony.Mms.CONTENT_URI, true, observer)
        onDispose {
            context.unregisterReceiver(receiver)
            context.contentResolver.unregisterContentObserver(observer)
        }
    }
    var showCompose by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedConversation by remember { mutableStateOf<ConversationPreview?>(null) }
    var hasPlayedHomeEntrance by remember { mutableStateOf(false) }

    when {
        !hasSmsPermission -> SmsPermissionScreen(onRequestPermission = {
            permissionLauncher.launch(arrayOf(Manifest.permission.READ_SMS, WRITE_SMS_PERMISSION))
        })
        selectedConversation != null -> ConversationDetailScreen(
            conversation = selectedConversation!!,
            onBack = {
                selectedConversation = null
                smsConversations = loadSmsConversations(context)
            }
        )
        showCompose -> NewMessageScreen(
            onBack = { showCompose = false },
            onStartConversation = { conversation ->
                selectedConversation = conversation
                showCompose = false
            }
        )
        else -> ConversationsScreen(
            selectedTab = selectedTab,
            conversationsFromSms = smsConversations,
            onTabSelected = { selectedTab = it },
            onNewMessage = { showCompose = true },
            onOpenConversation = { selectedConversation = it },
            playEntrance = !hasPlayedHomeEntrance,
            onEntranceStarted = { hasPlayedHomeEntrance = true }
        )
    }
}

@Composable
private fun ConversationsScreen(
    selectedTab: Int,
    conversationsFromSms: List<ConversationPreview>,
    onTabSelected: (Int) -> Unit,
    onNewMessage: () -> Unit,
    onOpenConversation: (ConversationPreview) -> Unit,
    playEntrance: Boolean,
    onEntranceStarted: () -> Unit
) {
    val context = LocalContext.current
    val tabs = listOf("threads", "spam")
    val tabWidths = remember { mutableStateListOf(0, 0) }
    val conversations = remember { mutableStateListOf<ConversationPreview>() }
    LaunchedEffect(conversationsFromSms) {
        conversations.clear()
        conversations.addAll(conversationsFromSms)
    }
    val selectedConversations = remember { mutableStateListOf<String>() }
    var selectionMode by remember { mutableStateOf(false) }
    val pagerState = rememberPagerState(
        initialPage = selectedTab,
        pageCount = { tabs.size }
    )
    val scope = rememberCoroutineScope()
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var menuExpanded by remember { mutableStateOf(false) }
    var selectedMenuItem by remember { mutableStateOf<String?>(null) }
    var entranceStarted by remember { mutableStateOf(!playEntrance) }
    LaunchedEffect(Unit) {
        if (playEntrance) {
            onEntranceStarted()
            delay(60)
        }
        entranceStarted = true
    }
    val titleEntrance by animateFloatAsState(
        targetValue = if (entranceStarted) 1f else 0f,
        animationSpec = tween(durationMillis = 480),
        label = "homeTitleEntrance"
    )
    val tabsEntrance by animateFloatAsState(
        targetValue = if (entranceStarted) 1f else 0f,
        animationSpec = tween(durationMillis = 520, delayMillis = 90),
        label = "homeTabsEntrance"
    )
    val contentEntrance by animateFloatAsState(
        targetValue = if (entranceStarted) 1f else 0f,
        animationSpec = tween(durationMillis = 560, delayMillis = 180),
        label = "homeContentEntrance"
    )
    val actionBarEntrance by animateFloatAsState(
        targetValue = if (entranceStarted) 1f else 0f,
        animationSpec = tween(durationMillis = 500, delayMillis = 250),
        label = "homeActionBarEntrance"
    )
    val density = LocalDensity.current.density

    LaunchedEffect(selectedTab) {
        if (pagerState.currentPage != selectedTab) {
            pagerState.animateScrollToPage(selectedTab)
        }
    }
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }.collect { page ->
            onTabSelected(page)
        }
    }

    val appBarColor = Color(0xFF202020)
    val appBarContent = Color.White

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            Column(
                modifier = Modifier.graphicsLayer {
                    alpha = actionBarEntrance
                    translationY = (1f - actionBarEntrance) * 30f * density
                    rotationX = (1f - actionBarEntrance) * -55f
                    cameraDistance = 16f * density
                }
            ) {
                if (menuExpanded) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(appBarColor)
                            .padding(start = 22.dp, end = 22.dp, top = 8.dp, bottom = 12.dp)
                    ) {
                        listOf("mark all as read", "blocked", "settings")
                            .forEach { item ->
                                Text(
                                    text = item,
                                    color = appBarContent,
                                    fontSize = 16.sp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            menuExpanded = false
                                            if (item == "mark all as read") {
                                                scope.launch {
                                                    markAllSmsAsRead(context)
                                                }
                                                selectedConversations.clear()
                                                selectionMode = false
                                            } else {
                                                selectedMenuItem = item
                                            }
                                        }
                                        .padding(vertical = 11.dp)
                                )
                            }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(68.dp)
                        .background(appBarColor)
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MainActionIcon(Icons.Default.Add, "New message", appBarContent) {
                            menuExpanded = false
                            onNewMessage()
                        }
                        MainActionIcon(Icons.Default.Search, "Search conversations", appBarContent) {
                            searchOpen = !searchOpen
                            if (!searchOpen) searchQuery = ""
                            menuExpanded = false
                        }
                        MainActionIcon(Icons.Default.CheckBox, "Select conversations", appBarContent) {
                            selectionMode = !selectionMode
                            selectedConversations.clear()
                            menuExpanded = false
                        }
                    }
                    IconButton(
                        onClick = { menuExpanded = !menuExpanded },
                        modifier = Modifier.align(Alignment.CenterEnd).size(48.dp)
                    ) {
                        Icon(Icons.Default.MoreHoriz, contentDescription = if (menuExpanded) "Close menu" else "More options", tint = appBarContent)
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Text(
                text = "MESSAGES",
                fontSize = 11.sp,
                letterSpacing = 2.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.62f),
                modifier = Modifier
                    .padding(start = 24.dp, top = 24.dp, bottom = 2.dp)
                    .graphicsLayer {
                        alpha = titleEntrance
                        translationY = (1f - titleEntrance) * 22f * density
                        rotationX = (1f - titleEntrance) * -65f
                        cameraDistance = 16f * density
                    }
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(88.dp)
                    .clipToBounds()
                    .graphicsLayer {
                        alpha = tabsEntrance
                        translationY = (1f - tabsEntrance) * 34f * density
                        rotationX = (1f - tabsEntrance) * -58f
                        cameraDistance = 16f * density
                    }
            ) {
                val density = LocalDensity.current
                val gapPx = with(density) { 18.dp.toPx() }
                // Keep page zero anchored at the start; the signed offset advances
                // continuously as the pager moves forward or backward.
                val pagePosition = (pagerState.currentPage +
                    pagerState.currentPageOffsetFraction).coerceIn(0f, tabs.lastIndex.toFloat())
                val page = pagePosition.toInt().coerceAtMost(tabs.lastIndex)
                val pageFraction = if (page == tabs.lastIndex) 0f else pagePosition - page
                val precedingWidth = (0 until page).sumOf { tabWidths[it] }
                val targetOffset = precedingWidth + page * gapPx +
                    pageFraction * (tabWidths[page] + gapPx)
                Row(
                    modifier = Modifier
                        .padding(start = 24.dp)
                        .wrapContentWidth(align = Alignment.Start, unbounded = true)
                        .graphicsLayer {
                            // Align the active label with its page using measured label widths.
                            translationX = -targetOffset
                        },
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    tabs.forEachIndexed { index, label ->
                        Text(
                            text = label,
                            fontSize = 72.sp,
                            lineHeight = 78.sp,
                            letterSpacing = (-2).sp,
                            fontWeight = FontWeight.Light,
                            color = MaterialTheme.colorScheme.onBackground.copy(
                                alpha = if (pagerState.currentPage == index) 1f else 0.55f
                            ),
                            modifier = Modifier
                                .onSizeChanged { tabWidths[index] = it.width }
                                .clickable {
                                    scope.launch { pagerState.animateScrollToPage(index) }
                                }
                        )
                    }
                }
            }

            if (searchOpen) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 8.dp),
                    placeholder = { Text("Search conversations") },
                    singleLine = true
                )
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxSize()
                    .animateContentSize()
                    .graphicsLayer {
                        alpha = contentEntrance
                        translationY = (1f - contentEntrance) * 42f * density
                        rotationX = (1f - contentEntrance) * -48f
                        cameraDistance = 16f * density
                    }
            ) { page ->
                ConversationListPage(
                    selectedPage = page,
                    searchQuery = searchQuery,
                    conversations = conversations,
                    selectionMode = selectionMode,
                    selectedConversations = selectedConversations,
                    onConversationSelected = { name ->
                        if (name in selectedConversations) selectedConversations.remove(name)
                        else selectedConversations.add(name)
                    },
                    onOpenConversation = onOpenConversation,
                    onNewMessage = onNewMessage,
                    playEntrance = playEntrance
                )
            }
        }
    }

    selectedMenuItem?.let { item ->
        AlertDialog(
            onDismissRequest = { selectedMenuItem = null },
            shape = RoundedCornerShape(0.dp),
            containerColor = if (isSystemInDarkTheme()) Color(0xFF202020) else Color(0xFFE0E0E0),
            titleContentColor = if (isSystemInDarkTheme()) Color.White else Color.Black,
            textContentColor = if (isSystemInDarkTheme()) Color.White else Color.Black,
            title = { Text(text = item, fontWeight = FontWeight.Light) },
            text = {
                Text("This section will be implemented as nexis Messages gains its messaging features.")
            },
            confirmButton = {
                TextButton(
                    onClick = { selectedMenuItem = null },
                    modifier = Modifier.border(1.dp, if (isSystemInDarkTheme()) Color.White else Color.Black, RoundedCornerShape(0.dp)),
                    colors = ButtonDefaults.textButtonColors(contentColor = if (isSystemInDarkTheme()) Color.White else Color.Black)
                ) {
                    Text("OK")
                }
            }
        )
    }
}

private data class ConversationPreview(
    val name: String,
    val message: String,
    val time: String,
    val unreadCount: Int = 0,
    val spam: Boolean = false,
    val threadId: Long = -1L,
    val address: String = "",
    val latestTimestamp: Long = 0L
)

private val previewConversations = emptyList<ConversationPreview>()


@Composable
private fun SmsPermissionScreen(onRequestPermission: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(28.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.Start
    ) {
        Text("MESSAGES", fontSize = 11.sp, letterSpacing = 2.sp,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.62f))
        Spacer(Modifier.height(18.dp))
        Text("your messages", fontSize = 42.sp, lineHeight = 48.sp,
            fontWeight = FontWeight.Light, color = MaterialTheme.colorScheme.onBackground)
        Spacer(Modifier.height(14.dp))
        Text("Allow nexis Messages to read and update your SMS inbox so unread messages can be marked as read.",
            fontSize = 15.sp, lineHeight = 22.sp,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f))
        Spacer(Modifier.height(24.dp))
        Button(onClick = onRequestPermission) { Text("ALLOW SMS ACCESS") }
    }
}

private suspend fun markSmsThreadAsRead(context: Context, threadId: Long) {
    if (threadId < 0L ||
        ContextCompat.checkSelfPermission(context, WRITE_SMS_PERMISSION) != PackageManager.PERMISSION_GRANTED
    ) return

    val changed = withContext(Dispatchers.IO) {
        val values = ContentValues().apply {
            put(Telephony.Sms.READ, 1)
            put(Telephony.Sms.SEEN, 1)
        }
        val smsChanged = context.contentResolver.update(
            Telephony.Sms.CONTENT_URI,
            values,
            "${Telephony.Sms.THREAD_ID} = ? AND ${Telephony.Sms.TYPE} = ? AND ${Telephony.Sms.READ} = 0",
            arrayOf(threadId.toString(), Telephony.Sms.MESSAGE_TYPE_INBOX.toString())
        )
        val mmsChanged = context.contentResolver.update(
            Telephony.Mms.CONTENT_URI,
            values,
            "${Telephony.Mms.THREAD_ID} = ? AND ${Telephony.Mms.MESSAGE_BOX} = ? AND ${Telephony.Mms.READ} = 0",
            arrayOf(threadId.toString(), "1")
        )
        smsChanged + mmsChanged
    }
    if (changed > 0) {
        context.sendBroadcast(Intent(ACTION_SMS_DATABASE_CHANGED).setPackage(context.packageName))
    }
}

private suspend fun markAllSmsAsRead(context: Context) {
    if (ContextCompat.checkSelfPermission(context, WRITE_SMS_PERMISSION) != PackageManager.PERMISSION_GRANTED) {
        return
    }

    withContext(Dispatchers.IO) {
        val values = ContentValues().apply {
            put(Telephony.Sms.READ, 1)
            put(Telephony.Sms.SEEN, 1)
        }
        context.contentResolver.update(
            Telephony.Sms.CONTENT_URI,
            values,
            "${Telephony.Sms.TYPE} = ? AND ${Telephony.Sms.READ} = 0",
            arrayOf(Telephony.Sms.MESSAGE_TYPE_INBOX.toString())
        )
        context.contentResolver.update(
            Telephony.Mms.CONTENT_URI,
            values,
            "${Telephony.Mms.MESSAGE_BOX} = ? AND ${Telephony.Mms.READ} = 0",
            arrayOf("1")
        )
    }
    context.sendBroadcast(Intent(ACTION_SMS_DATABASE_CHANGED).setPackage(context.packageName))
}

private fun loadSmsConversations(context: android.content.Context): List<ConversationPreview> {
    val grouped = linkedMapOf<Long, ConversationPreview>()
    val smsProjection = arrayOf(
        Telephony.Sms.THREAD_ID, Telephony.Sms.ADDRESS, Telephony.Sms.BODY,
        Telephony.Sms.DATE, Telephony.Sms.READ
    )
    context.contentResolver.query(
        Telephony.Sms.CONTENT_URI, smsProjection, null, null, "${Telephony.Sms.DATE} DESC"
    )?.use { cursor ->
        val threadCol = cursor.getColumnIndexOrThrow(Telephony.Sms.THREAD_ID)
        val addressCol = cursor.getColumnIndexOrThrow(Telephony.Sms.ADDRESS)
        val bodyCol = cursor.getColumnIndexOrThrow(Telephony.Sms.BODY)
        val dateCol = cursor.getColumnIndexOrThrow(Telephony.Sms.DATE)
        val readCol = cursor.getColumnIndexOrThrow(Telephony.Sms.READ)
        while (cursor.moveToNext()) {
            val threadId = cursor.getLong(threadCol)
            val address = cursor.getString(addressCol).orEmpty()
            val date = cursor.getLong(dateCol)
            val existing = grouped[threadId]
            if (existing == null) {
                val time = android.text.format.DateUtils.getRelativeTimeSpanString(
                    date, System.currentTimeMillis(),
                    android.text.format.DateUtils.MINUTE_IN_MILLIS
                ).toString()
                grouped[threadId] = ConversationPreview(
                    name = if (address.isBlank()) {
                        "Unknown number"
                    } else {
                        resolveContactName(context, address)
                    },
                    message = cursor.getString(bodyCol).orEmpty(),
                    time = time,
                    unreadCount = if (cursor.getInt(readCol) == 0) 1 else 0,
                    threadId = threadId,
                    address = address,
                    latestTimestamp = date
                )
            } else if (cursor.getInt(readCol) == 0) {
                grouped[threadId] = existing.copy(unreadCount = existing.unreadCount + 1)
            }
        }
    }

    val mmsProjection = arrayOf(
        Telephony.Mms._ID, Telephony.Mms.THREAD_ID, Telephony.Mms.DATE,
        Telephony.Mms.READ, Telephony.Mms.MESSAGE_BOX, Telephony.Mms.SUBJECT
    )
    context.contentResolver.query(
        Telephony.Mms.CONTENT_URI, mmsProjection, null, null, "${Telephony.Mms.DATE} DESC"
    )?.use { cursor ->
        val idCol = cursor.getColumnIndexOrThrow(Telephony.Mms._ID)
        val threadCol = cursor.getColumnIndexOrThrow(Telephony.Mms.THREAD_ID)
        val dateCol = cursor.getColumnIndexOrThrow(Telephony.Mms.DATE)
        val readCol = cursor.getColumnIndexOrThrow(Telephony.Mms.READ)
        val boxCol = cursor.getColumnIndexOrThrow(Telephony.Mms.MESSAGE_BOX)
        val subjectCol = cursor.getColumnIndex(Telephony.Mms.SUBJECT)
        while (cursor.moveToNext()) {
            val threadId = cursor.getLong(threadCol)
            val date = cursor.getLong(dateCol) * 1000L
            val isIncoming = cursor.getInt(boxCol) == 1
            val unread = isIncoming && cursor.getInt(readCol) == 0
            val subject = if (subjectCol >= 0) cursor.getString(subjectCol).orEmpty() else ""
            val preview = subject.ifBlank { "Photo or multimedia message" }
            val existing = grouped[threadId]
            if (existing == null) {
                val time = android.text.format.DateUtils.getRelativeTimeSpanString(
                    date, System.currentTimeMillis(),
                    android.text.format.DateUtils.MINUTE_IN_MILLIS
                ).toString()
                grouped[threadId] = ConversationPreview(
                    name = "MMS conversation",
                    message = preview,
                    time = time,
                    unreadCount = if (unread) 1 else 0,
                    threadId = threadId,
                    latestTimestamp = date
                )
            } else {
                grouped[threadId] = existing.copy(
                    message = if (date > existing.latestTimestamp) preview else existing.message,
                    time = if (date > existing.latestTimestamp) {
                        android.text.format.DateUtils.getRelativeTimeSpanString(
                            date, System.currentTimeMillis(),
                            android.text.format.DateUtils.MINUTE_IN_MILLIS
                        ).toString()
                    } else existing.time,
                    unreadCount = existing.unreadCount + if (unread) 1 else 0,
                    latestTimestamp = maxOf(existing.latestTimestamp, date)
                )
            }
        }
    }
    return grouped.values.sortedByDescending { it.latestTimestamp }
}

@Composable
private fun ConversationListPage(
    selectedPage: Int,
    searchQuery: String,
    conversations: List<ConversationPreview>,
    selectionMode: Boolean,
    selectedConversations: List<String>,
    onConversationSelected: (String) -> Unit,
    onOpenConversation: (ConversationPreview) -> Unit,
    onNewMessage: () -> Unit,
    playEntrance: Boolean
) {
    val visibleConversations = conversations.filter { conversation ->
        val matchesTab = if (selectedPage == 1) conversation.spam else !conversation.spam
        val matchesSearch = searchQuery.isBlank() ||
            conversation.name.contains(searchQuery, ignoreCase = true) ||
            conversation.message.contains(searchQuery, ignoreCase = true)
        matchesTab && matchesSearch
    }

    if (visibleConversations.isEmpty()) {
        EmptyConversationsPage(
            selectedPage = selectedPage,
            searchQuery = searchQuery,
            onNewMessage = onNewMessage
        )
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(top = 8.dp, bottom = 16.dp)
        ) {
            visibleConversations.forEachIndexed { index, conversation ->
                ConversationRow(
                    conversation = conversation,
                    selectionMode = selectionMode,
                    selected = conversation.name in selectedConversations,
                    onClick = {
                        if (selectionMode) onConversationSelected(conversation.name)
                        else onOpenConversation(conversation)
                    },
                    entranceDelay = if (playEntrance) index * 48 else 0
                )
                if (index != conversations.lastIndex) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 24.dp, end = 24.dp)
                            .height(1.dp)
                            .background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.10f))
                    )
                }
            }
        }
    }
}

@Composable
private fun ConversationRow(
    conversation: ConversationPreview,
    selectionMode: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    entranceDelay: Int = 0
) {
    var rowVisible by remember { mutableStateOf(entranceDelay == 0) }
    LaunchedEffect(entranceDelay) {
        if (entranceDelay > 0) { delay(entranceDelay.toLong()); rowVisible = true }
    }
    val rowProgress by animateFloatAsState(
        targetValue = if (rowVisible) 1f else 0f,
        animationSpec = tween(420, easing = FastOutSlowInEasing),
        label = "conversationRowEntrance"
    )
    val rowDensity = LocalDensity.current.density
    val textColor = MaterialTheme.colorScheme.onBackground
    val secondaryColor = textColor.copy(alpha = 0.58f)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = rowProgress
                translationY = (1f - rowProgress) * 34f * rowDensity
                translationX = (1f - rowProgress) * -18f * rowDensity
                rotationY = (1f - rowProgress) * -32f
                cameraDistance = 18f * rowDensity
            }
            .clickable(onClick = onClick)
            .background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.10f) else Color.Transparent)
            .padding(horizontal = 24.dp, vertical = 17.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (selectionMode) {
            Box(
                modifier = Modifier
                    .padding(end = 14.dp)
                    .size(20.dp)
                    .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent, CircleShape)
            ) {
                if (selected) {
                    Icon(Icons.Default.CheckBox, contentDescription = "Selected", tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(20.dp))
                }
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = conversation.name,
                    fontSize = 20.sp,
                    lineHeight = 25.sp,
                    fontWeight = if (conversation.unreadCount > 0) FontWeight.Medium else FontWeight.Light,
                    color = textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (conversation.unreadCount > 0) {
                    Spacer(Modifier.width(9.dp))
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .background(MaterialTheme.colorScheme.primary, CircleShape)
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = conversation.message,
                fontSize = 14.sp,
                lineHeight = 19.sp,
                color = if (conversation.unreadCount > 0) textColor.copy(alpha = 0.82f) else secondaryColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = conversation.time,
                fontSize = 11.sp,
                color = secondaryColor
            )
            if (conversation.unreadCount > 0) {
                Spacer(Modifier.height(7.dp))
                Text(
                    text = conversation.unreadCount.toString(),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun EmptyConversationsPage(
    selectedPage: Int,
    searchQuery: String,
    onNewMessage: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp, vertical = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .background(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.ChatBubbleOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(38.dp)
                )
            }
            Spacer(modifier = Modifier.height(22.dp))
            Text(
                text = when {
                    searchQuery.isNotBlank() -> "No results"
                    selectedPage == 1 -> "No spam"
                    else -> "No threads yet"
                },
                fontSize = 23.sp,
                fontWeight = FontWeight.Light,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(9.dp))
            Text(
                text = when {
                    searchQuery.isNotBlank() -> "Try searching for a different name or message."
                    selectedPage == 1 -> "Messages identified as spam will appear here."
                    else -> "Your conversations will appear here once they're available."
                },
                fontSize = 14.sp,
                lineHeight = 21.sp,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.60f)
            )
            if (selectedPage == 0 && searchQuery.isBlank()) {
                Spacer(modifier = Modifier.height(22.dp))
                Button(
                    onClick = onNewMessage,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Text(
                        text = "START A CONVERSATION",
                        fontSize = 12.sp,
                        letterSpacing = 0.7.sp
                    )
                }
            }
        }
    }
}


private const val ACTION_SMS_DATABASE_CHANGED = "com.nexis.messages.SMS_DATABASE_CHANGED"
private const val ACTION_SMS_SEND_RESULT = "com.nexis.messages.SMS_SEND_RESULT"

private fun sendMmsImageMessage(
    context: Context,
    address: String,
    threadId: Long,
    imageUri: Uri,
    caption: String
): String? {
    if (address.isBlank()) return "No recipient phone number was provided."

    var bitmap: android.graphics.Bitmap? = null
    return try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        val boundsLoaded = context.contentResolver.openInputStream(imageUri)?.use {
            BitmapFactory.decodeStream(it, null, bounds)
        }
        if (boundsLoaded == null && (bounds.outWidth <= 0 || bounds.outHeight <= 0)) {
            return "Android couldn't read the selected image."
        }

        var sampleSize = 1
        val largestDimension = maxOf(bounds.outWidth, bounds.outHeight)
        while (largestDimension / sampleSize > 1600) {
            sampleSize *= 2
        }

        bitmap = context.contentResolver.openInputStream(imageUri)?.use { stream ->
            BitmapFactory.decodeStream(
                stream,
                null,
                BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                    inPreferredConfig = android.graphics.Bitmap.Config.RGB_565
                }
            )
        } ?: return "Android opened the image picker result, but couldn't decode the image."

        if (bitmap.width <= 0 || bitmap.height <= 0) {
            return "The selected image has invalid dimensions."
        }
        val validationStream = java.io.ByteArrayOutputStream()
        val encodedSuccessfully = bitmap.compress(
            android.graphics.Bitmap.CompressFormat.JPEG,
            90,
            validationStream
        )
        val encodedImage = validationStream.toByteArray()
        validationStream.close()
        if (!encodedSuccessfully || encodedImage.isEmpty()) {
            return "The selected image couldn't be encoded as JPEG."
        }

        val settings = MmsSettings().apply {
            setUseSystemSending(true)
        }
        val message = MmsMessage(caption, address).apply {
            setImage(bitmap)
        }
        val transaction = MmsTransaction(context, settings).apply {
            setExplicitBroadcastForSentMms(Intent(context, NexisMmsSentReceiver::class.java))
        }
        transaction.sendNewMessage(message, threadId)
        context.sendBroadcast(
            Intent(ACTION_SMS_DATABASE_CHANGED).setPackage(context.packageName)
        )
        null
    } catch (exception: Exception) {
        val detail = exception.message?.takeIf { it.isNotBlank() }
        "Error: ${exception.javaClass.simpleName}" + (detail?.let { " — $it" } ?: ".")
    } finally {
        bitmap?.recycle()
    }
}

private fun sendSmsMessage(context: Context, address: String, body: String): Boolean {
    if (address.isBlank() || body.isBlank()) return false
    var messageUri: Uri? = null
    return try {
        val threadId = Telephony.Threads.getOrCreateThreadId(context, address)
        val values = ContentValues().apply {
            put(Telephony.Sms.THREAD_ID, threadId)
            put(Telephony.Sms.ADDRESS, address)
            put(Telephony.Sms.BODY, body)
            put(Telephony.Sms.DATE, System.currentTimeMillis())
            put(Telephony.Sms.READ, 1)
            put(Telephony.Sms.TYPE, Telephony.Sms.MESSAGE_TYPE_OUTBOX)
        }
        val insertedUri = context.contentResolver.insert(Telephony.Sms.Outbox.CONTENT_URI, values)
            ?: return false
        messageUri = insertedUri

        val parts = SmsManager.getDefault().divideMessage(body)
        val sentIntents = ArrayList<PendingIntent>()
        parts.indices.forEach { index ->
            val callback = Intent(context, SmsSendStatusReceiver::class.java).apply {
                action = ACTION_SMS_SEND_RESULT
                data = Uri.parse("nexis-sms://send-result/${insertedUri.lastPathSegment}/$index")
                putExtra("message_uri", insertedUri.toString())
            }
            sentIntents.add(
                PendingIntent.getBroadcast(
                    context,
                    insertedUri.hashCode() + index,
                    callback,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
        }
        val smsManager = SmsManager.getDefault()
        if (parts.size > 1) {
            smsManager.sendMultipartTextMessage(address, null, parts, sentIntents, null)
        } else {
            smsManager.sendTextMessage(address, null, body, sentIntents.firstOrNull(), null)
        }
        context.sendBroadcast(Intent(ACTION_SMS_DATABASE_CHANGED).setPackage(context.packageName))
        true
    } catch (_: Exception) {
        messageUri?.let { uri ->
            val failed = ContentValues().apply {
                put(Telephony.Sms.TYPE, Telephony.Sms.MESSAGE_TYPE_FAILED)
            }
            runCatching { context.contentResolver.update(uri, failed, null, null) }
        }
        context.sendBroadcast(Intent(ACTION_SMS_DATABASE_CHANGED).setPackage(context.packageName))
        false
    }
}

class SmsDeliverReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_DELIVER_ACTION) return
        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (messages.isNullOrEmpty()) return
        val address = messages.firstOrNull()?.originatingAddress.orEmpty()
        if (address.isBlank()) return
        val body = messages.joinToString(separator = "") { it.messageBody.orEmpty() }
        val timestamp = messages.minOfOrNull { it.timestampMillis } ?: System.currentTimeMillis()
        val values = ContentValues().apply {
            put(Telephony.Sms.ADDRESS, address)
            put(Telephony.Sms.BODY, body)
            put(Telephony.Sms.DATE, timestamp)
            put(Telephony.Sms.READ, 0)
            put(Telephony.Sms.SEEN, 0)
            put(Telephony.Sms.TYPE, Telephony.Sms.MESSAGE_TYPE_INBOX)
        }
        runCatching {
            context.contentResolver.insert(Telephony.Sms.Inbox.CONTENT_URI, values)
        }.onSuccess {
            context.sendBroadcast(Intent(ACTION_SMS_DATABASE_CHANGED).setPackage(context.packageName))
        }
    }
}

class SmsSendStatusReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_SMS_SEND_RESULT) return
        val uri = intent.getStringExtra("message_uri")?.let(Uri::parse) ?: return
        val sent = resultCode == Activity.RESULT_OK
        val values = ContentValues().apply {
            put(
                Telephony.Sms.TYPE,
                if (sent) Telephony.Sms.MESSAGE_TYPE_SENT else Telephony.Sms.MESSAGE_TYPE_FAILED
            )
            if (sent) put(Telephony.Sms.STATUS, 0)
        }
        runCatching { context.contentResolver.update(uri, values, null, null) }
        context.sendBroadcast(Intent(ACTION_SMS_DATABASE_CHANGED).setPackage(context.packageName))
    }
}

private data class ConversationMessage(
    val id: Long,
    val text: String,
    val sentByMe: Boolean,
    val time: String,
    val dateLabel: String,
    val isRead: Boolean,
    val timestamp: Long,
    val imageUris: List<Uri> = emptyList(),
    val mmsStatusText: String? = null,
    val senderLabel: String? = null
)

private fun resolveContactName(context: Context, phoneNumber: String): String {
    if (phoneNumber.isBlank() ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED
    ) return phoneNumber

    return runCatching {
        val lookupUri = Uri.withAppendedPath(
            ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
            Uri.encode(phoneNumber)
        )
        context.contentResolver.query(
            lookupUri,
            arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0)?.takeIf { it.isNotBlank() } else null
        }
    }.getOrNull() ?: phoneNumber
}

private fun loadMmsSenderAddress(context: Context, mmsId: Long): String {
    return runCatching {
        context.contentResolver.query(
            Uri.parse("content://mms/$mmsId/addr"),
            arrayOf("address", "type"),
            null,
            null,
            null
        )?.use { cursor ->
            val addressCol = cursor.getColumnIndex("address")
            val typeCol = cursor.getColumnIndex("type")
            if (addressCol < 0 || typeCol < 0) return@use ""
            var sender = ""
            while (cursor.moveToNext()) {
                if (cursor.getInt(typeCol) == 137) {
                    sender = cursor.getString(addressCol).orEmpty()
                    break
                }
            }
            sender
        }.orEmpty()
    }.getOrDefault("")
}

private suspend fun loadSmsMessages(
    context: android.content.Context,
    threadId: Long
): List<ConversationMessage> = withContext(Dispatchers.IO) {
    if (threadId < 0L) return@withContext emptyList()
    val messages = mutableListOf<ConversationMessage>()
    val smsProjection = arrayOf(
        Telephony.Sms._ID, Telephony.Sms.BODY, Telephony.Sms.DATE,
        Telephony.Sms.TYPE, Telephony.Sms.READ, Telephony.Sms.ADDRESS
    )
    context.contentResolver.query(
        Telephony.Sms.CONTENT_URI, smsProjection,
        "${Telephony.Sms.THREAD_ID} = ?", arrayOf(threadId.toString()),
        "${Telephony.Sms.DATE} ASC"
    )?.use { cursor ->
        val idCol = cursor.getColumnIndexOrThrow(Telephony.Sms._ID)
        val bodyCol = cursor.getColumnIndexOrThrow(Telephony.Sms.BODY)
        val dateCol = cursor.getColumnIndexOrThrow(Telephony.Sms.DATE)
        val typeCol = cursor.getColumnIndexOrThrow(Telephony.Sms.TYPE)
        val readCol = cursor.getColumnIndexOrThrow(Telephony.Sms.READ)
        val addressCol = cursor.getColumnIndexOrThrow(Telephony.Sms.ADDRESS)
        while (cursor.moveToNext()) {
            val timestamp = cursor.getLong(dateCol)
            val type = cursor.getInt(typeCol)
            val sentByMe = type != Telephony.Sms.MESSAGE_TYPE_INBOX
            val senderAddress = cursor.getString(addressCol).orEmpty()
            messages.add(
                ConversationMessage(
                    id = cursor.getLong(idCol),
                    text = cursor.getString(bodyCol).orEmpty(),
                    sentByMe = sentByMe,
                    time = android.text.format.DateUtils.formatDateTime(
                        context, timestamp, android.text.format.DateUtils.FORMAT_SHOW_TIME
                    ),
                    dateLabel = android.text.format.DateUtils.formatDateTime(
                        context, timestamp,
                        android.text.format.DateUtils.FORMAT_SHOW_DATE or
                            android.text.format.DateUtils.FORMAT_SHOW_YEAR
                    ),
                    isRead = cursor.getInt(readCol) != 0,
                    timestamp = timestamp,
                    senderLabel = if (!sentByMe && senderAddress.isNotBlank()) {
                        resolveContactName(context, senderAddress)
                    } else null
                )
            )
        }
    }

    val mmsProjection = arrayOf(
        Telephony.Mms._ID, Telephony.Mms.DATE, Telephony.Mms.MESSAGE_BOX,
        Telephony.Mms.READ, Telephony.Mms.SUBJECT
    )
    context.contentResolver.query(
        Telephony.Mms.CONTENT_URI, mmsProjection,
        "${Telephony.Mms.THREAD_ID} = ?", arrayOf(threadId.toString()),
        "${Telephony.Mms.DATE} ASC"
    )?.use { cursor ->
        val idCol = cursor.getColumnIndexOrThrow(Telephony.Mms._ID)
        val dateCol = cursor.getColumnIndexOrThrow(Telephony.Mms.DATE)
        val boxCol = cursor.getColumnIndexOrThrow(Telephony.Mms.MESSAGE_BOX)
        val readCol = cursor.getColumnIndexOrThrow(Telephony.Mms.READ)
        val subjectCol = cursor.getColumnIndex(Telephony.Mms.SUBJECT)
        while (cursor.moveToNext()) {
            val mmsId = cursor.getLong(idCol)
            val timestamp = cursor.getLong(dateCol) * 1000L
            val sentByMe = cursor.getInt(boxCol) != 1
            val subject = if (subjectCol >= 0) cursor.getString(subjectCol).orEmpty() else ""
            val senderAddress = if (!sentByMe) loadMmsSenderAddress(context, mmsId) else ""
            val imageUris = mutableListOf<Uri>()
            var textPart: String? = null
            val partsUri = Uri.parse("content://mms/part")
            context.contentResolver.query(
                partsUri, arrayOf("_id", "ct", "text"), "mid = ?",
                arrayOf(mmsId.toString()), null
            )?.use { parts ->
                val partIdCol = parts.getColumnIndexOrThrow("_id")
                val typeCol = parts.getColumnIndexOrThrow("ct")
                val textCol = parts.getColumnIndex("text")
                while (parts.moveToNext()) {
                    val contentType = parts.getString(typeCol).orEmpty()
                    if (contentType.startsWith("image/")) {
                        imageUris.add(Uri.parse("content://mms/part/" + parts.getLong(partIdCol)))
                    } else if (contentType == "text/plain" && textCol >= 0 && textPart == null) {
                        textPart = parts.getString(textCol)
                    }
                }
            }
            val body = textPart?.takeIf { it.isNotBlank() }
                ?: subject.takeIf { it.isNotBlank() }
                ?: if (imageUris.isNotEmpty()) "Photo message" else "Multimedia message"
            messages.add(
                ConversationMessage(
                    id = -mmsId,
                    text = body,
                    sentByMe = sentByMe,
                    time = android.text.format.DateUtils.formatDateTime(
                        context, timestamp, android.text.format.DateUtils.FORMAT_SHOW_TIME
                    ),
                    dateLabel = android.text.format.DateUtils.formatDateTime(
                        context, timestamp,
                        android.text.format.DateUtils.FORMAT_SHOW_DATE or
                            android.text.format.DateUtils.FORMAT_SHOW_YEAR
                    ),
                    isRead = cursor.getInt(readCol) != 0,
                    timestamp = timestamp,
                    imageUris = imageUris,
                    mmsStatusText = context.getSharedPreferences("mms_diagnostics", Context.MODE_PRIVATE)
                        .getString("${mmsId}_summary", null),
                    senderLabel = if (senderAddress.isNotBlank()) {
                        resolveContactName(context, senderAddress)
                    } else null
                )
            )
        }
    }
    messages.sortedBy { it.timestamp }
}

@Composable
private fun ConversationDetailScreen(
    conversation: ConversationPreview,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var detailEntrance by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { delay(35); detailEntrance = true }
    val detailProgress by animateFloatAsState(
        targetValue = if (detailEntrance) 1f else 0f,
        animationSpec = tween(360, easing = FastOutSlowInEasing),
        label = "conversationScreenEntrance"
    )
    val detailDensity = LocalDensity.current.density
    var pendingMessage by remember { mutableStateOf<String?>(null) }
    var lastSentBody by remember { mutableStateOf<String?>(null) }
    var lastSentAt by remember { mutableStateOf(0L) }
    var dialogMessage by remember { mutableStateOf<String?>(null) }
    var diagnosticDialogText by remember { mutableStateOf<String?>(null) }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var imageScale by remember { mutableFloatStateOf(1f) }
    var imageOffsetX by remember { mutableFloatStateOf(0f) }
    var imageOffsetY by remember { mutableFloatStateOf(0f) }
    val imageTransformState = androidx.compose.foundation.gestures.rememberTransformableState { zoomChange, panChange, _ ->
        imageScale = (imageScale * zoomChange).coerceIn(1f, 5f)
        imageOffsetX += panChange.x
        imageOffsetY += panChange.y
    }
    var draft by remember { mutableStateOf("") }
    var refreshToken by remember(conversation.threadId) { mutableIntStateOf(0) }
    val imagePickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { imageUri ->
        if (imageUri != null) {
            val caption = draft.trim()
            val sendError = sendMmsImageMessage(
                context = context,
                address = conversation.address,
                threadId = conversation.threadId,
                imageUri = imageUri,
                caption = caption
            )
            if (sendError == null) {
                if (caption.isNotEmpty()) {
                    lastSentBody = caption
                    lastSentAt = System.currentTimeMillis()
                }
                draft = ""
            } else {
                dialogMessage = "The image couldn't be sent. $sendError"
            }
        }
    }
    val sendSmsPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val pending = pendingMessage
        pendingMessage = null
        if (granted && !pending.isNullOrBlank()) {
            if (sendSmsMessage(context, conversation.address, pending)) {
                lastSentBody = pending
                lastSentAt = System.currentTimeMillis()
                draft = ""
            } else {
                dialogMessage = "The message couldn't be sent. Check the phone number and mobile service, then try again."
            }
        } else if (!granted) {
            dialogMessage = "SMS sending permission is needed to send messages."
        }
    }
    val contactsPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        refreshToken++
    }
    LaunchedEffect(conversation.threadId) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
        }
    }
    val messages = remember(conversation.threadId) { mutableStateListOf<ConversationMessage>() }
    val scrollState = rememberScrollState()
    val scrollScope = rememberCoroutineScope()
    var viewportTop by remember { mutableStateOf(0f) }
    val messagePositions = remember(conversation.threadId) { mutableMapOf<Long, Float>() }
    var hasLoadedMessages by remember(conversation.threadId) { mutableStateOf(false) }
    var newUnreadCount by remember(conversation.threadId) { mutableIntStateOf(0) }
    DisposableEffect(context, conversation.threadId) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                refreshToken++
            }
        }
        ContextCompat.registerReceiver(
            context,
            receiver,
            IntentFilter(ACTION_SMS_DATABASE_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                refreshToken++
            }
        }
        context.contentResolver.registerContentObserver(Telephony.Sms.CONTENT_URI, true, observer)
        context.contentResolver.registerContentObserver(Telephony.Mms.CONTENT_URI, true, observer)
        onDispose {
            context.unregisterReceiver(receiver)
            context.contentResolver.unregisterContentObserver(observer)
        }
    }
    LaunchedEffect(conversation.threadId, refreshToken) {
        val latestMessages = loadSmsMessages(context, conversation.threadId)
        val isInitialLoad = !hasLoadedMessages
        val firstUnreadId = if (isInitialLoad) {
            latestMessages.firstOrNull { !it.sentByMe && !it.isRead }?.id
        } else null
        val wasAtBottom = scrollState.maxValue - scrollState.value <= 64
        val existingIds = messages.mapTo(mutableSetOf()) { it.id }
        val newMessages = latestMessages.filter { it.id !in existingIds }

        latestMessages.forEach { latest ->
            val existingIndex = messages.indexOfFirst { it.id == latest.id }
            if (existingIndex < 0) {
                messages.add(latest)
            } else if (messages[existingIndex] != latest) {
                messages[existingIndex] = latest
            }
        }

        if (isInitialLoad) {
            hasLoadedMessages = true
            withFrameNanos { }
            val unreadTop = firstUnreadId?.let { messagePositions[it] }
            if (unreadTop != null) {
                val target = (scrollState.value + unreadTop - viewportTop).toInt().coerceAtLeast(0)
                scrollState.scrollTo(target.coerceAtMost(scrollState.maxValue))
            } else {
                scrollState.scrollTo(scrollState.maxValue)
            }
        } else if (newMessages.isNotEmpty()) {
            val hasOutgoingMessage = newMessages.any { it.sentByMe }
            val isRecentSelfEcho = newMessages.any { message ->
                !message.sentByMe &&
                    message.text == lastSentBody &&
                    lastSentAt > 0L &&
                    System.currentTimeMillis() - lastSentAt < 120_000L
            }
            if (wasAtBottom || hasOutgoingMessage || isRecentSelfEcho) {
                if (isRecentSelfEcho) {
                    lastSentBody = null
                    lastSentAt = 0L
                }
                newUnreadCount = 0
                withFrameNanos { }
                scrollState.animateScrollTo(scrollState.maxValue)
            } else {
                newUnreadCount += newMessages.count { !it.sentByMe }
            }
        }
        if (conversation.threadId >= 0L) {
            markSmsThreadAsRead(context, conversation.threadId)
        }
    }

    LaunchedEffect(scrollState) {
        snapshotFlow { scrollState.value to scrollState.maxValue }.collect { (value, maximum) ->
            if (maximum - value <= 64) newUnreadCount = 0
        }
    }
    var overflowOpen by remember { mutableStateOf(false) }
    val darkMode = isSystemInDarkTheme()
    val screenTextColor = MaterialTheme.colorScheme.onBackground
    val barColor = Color(0xFF202020)
    val incomingColor = if (darkMode) Color(0xFF292929) else Color(0xFFEAEAEA)
    val outgoingColor = Color(0xFF159ED5)
    val incomingShape = remember {
        GenericShape { size, _ ->
            moveTo(14f, 12f)
            lineTo(0f, 0f)
            lineTo(14f, 0f)
            lineTo(size.width, 0f)
            lineTo(size.width, size.height)
            lineTo(14f, size.height)
            close()
        }
    }
    val outgoingShape = remember {
        GenericShape { size, _ ->
            moveTo(0f, 0f)
            lineTo(size.width, 0f)
            lineTo(size.width, size.height)
            lineTo(size.width - 14f, size.height - 12f)
            lineTo(0f, size.height - 12f)
            close()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            Column(modifier = Modifier.fillMaxWidth().background(barColor)) {
                if (overflowOpen) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF303030))
                            .padding(horizontal = 22.dp, vertical = 8.dp)
                    ) {
                        listOf("conversation details", "search", "settings").forEach { item ->
                            Text(
                                text = item,
                                color = Color.White,
                                fontSize = 15.sp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        overflowOpen = false
                                        dialogMessage = when (item) {
                                            "conversation details" -> "Contact and conversation details will appear here."
                                            "search" -> "Search within this conversation will be added later."
                                            else -> "Conversation settings will be added later."
                                        }
                                    }
                                    .padding(vertical = 12.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(68.dp)
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    ConversationActionIcon(
                        icon = Icons.Default.Send,
                        description = "Send message",
                        enabled = draft.isNotBlank(),
                        onClick = {
                            val message = draft.trim()
                            if (message.isNotEmpty()) {
                                val permissionGranted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.SEND_SMS
                                ) == PackageManager.PERMISSION_GRANTED
                                if (permissionGranted) {
                                    if (sendSmsMessage(context, conversation.address, message)) {
                                        lastSentBody = message
                                        lastSentAt = System.currentTimeMillis()
                                        draft = ""
                                    } else {
                                        dialogMessage = "The message couldn't be sent. Check the phone number and mobile service, then try again."
                                    }
                                } else {
                                    pendingMessage = message
                                    sendSmsPermissionLauncher.launch(Manifest.permission.SEND_SMS)
                                }
                            }
                        }
                    )
                    ConversationActionIcon(
                        icon = Icons.Default.AttachFile,
                        description = "Add attachment",
                        onClick = { imagePickerLauncher.launch("image/*") }
                    )
                    ConversationActionIcon(
                        icon = Icons.Default.Mic,
                        description = "Voice message",
                        onClick = { dialogMessage = "Voice recording isn't available yet." }
                    )
                    IconButton(onClick = { overflowOpen = !overflowOpen }) {
                        Icon(Icons.Default.MoreHoriz, contentDescription = "More options", tint = Color.White)
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .graphicsLayer {
                    alpha = detailProgress
                    translationX = (1f - detailProgress) * 38f * detailDensity
                    rotationY = (1f - detailProgress) * 8f
                    cameraDistance = 20f * detailDensity
                }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp, top = 10.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = screenTextColor)
                }
                Text(
                    text = conversation.name.uppercase(),
                    fontSize = 22.sp,
                    lineHeight = 28.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.2.sp,
                    color = screenTextColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 8.dp, end = 20.dp)
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .onGloballyPositioned { viewportTop = it.positionInRoot().y }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    var previousDateLabel: String? = null
                    messages.forEach { message ->
                        key(message.id) {
                    if (message.dateLabel != previousDateLabel) {
                        Text(
                            text = message.dateLabel.uppercase(),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Normal,
                            color = screenTextColor.copy(alpha = 0.52f),
                            modifier = Modifier.padding(start = 16.dp, bottom = 8.dp)
                        )
                        previousDateLabel = message.dateLabel
                    }
                    var bubbleVisible by remember(message.id) { mutableStateOf(false) }
                    LaunchedEffect(message.id) { delay(35); bubbleVisible = true }
                    val bubbleProgress by animateFloatAsState(
                        targetValue = if (bubbleVisible) 1f else 0f,
                        animationSpec = tween(260, easing = FastOutSlowInEasing),
                        label = "messageBubbleEntrance"
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                alpha = bubbleProgress
                                translationY = (1f - bubbleProgress) * 14f * detailDensity
                                scaleX = 0.97f + 0.03f * bubbleProgress
                                scaleY = 0.97f + 0.03f * bubbleProgress
                            }
                            .onGloballyPositioned {
                                messagePositions[message.id] = it.positionInRoot().y
                            },
                        horizontalAlignment = if (message.sentByMe) Alignment.End else Alignment.Start
                    ) {
                        if (!message.sentByMe && !message.senderLabel.isNullOrBlank()) {
                            Text(
                                text = message.senderLabel,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = screenTextColor.copy(alpha = 0.72f),
                                modifier = Modifier
                                    .fillMaxWidth(0.84f)
                                    .padding(start = 14.dp, bottom = 5.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.84f)
                                .background(
                                    color = if (message.sentByMe) outgoingColor else incomingColor,
                                    shape = if (message.sentByMe) outgoingShape else incomingShape
                                )
                                .padding(
                                    start = 14.dp,
                                    end = 14.dp,
                                    top = if (message.sentByMe) 12.dp else 14.dp,
                                    bottom = 12.dp
                                )
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.End
                            ) {
                                message.imageUris.forEach { imageUri ->
                                    val bitmap = remember(imageUri) {
                                        runCatching {
                                            context.contentResolver.openInputStream(imageUri)?.use {
                                                BitmapFactory.decodeStream(it)?.asImageBitmap()
                                            }
                                        }.getOrNull()
                                    }
                                    if (bitmap != null) {
                                        Image(
                                            bitmap = bitmap,
                                            contentDescription = "Open full image",
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(220.dp)
                                                .padding(bottom = 6.dp)
                                                .clickable {
                                                    imageScale = 1f
                                                    imageOffsetX = 0f
                                                    imageOffsetY = 0f
                                                    selectedImageUri = imageUri
                                                },
                                            contentScale = ContentScale.Crop
                                        )
                                    }
                                }
                                if (message.text.isNotBlank() && message.text != "Photo message") {
                                    Text(
                                        text = message.text,
                                        modifier = Modifier.fillMaxWidth(),
                                        fontSize = 16.sp,
                                        lineHeight = 23.sp,
                                        color = if (message.sentByMe) Color.White else screenTextColor
                                    )
                                }
                                message.mmsStatusText?.let { status ->
                                    Text(
                                        text = status,
                                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp).clickable {
                                            diagnosticDialogText = context.getSharedPreferences(
                                                "mms_diagnostics", Context.MODE_PRIVATE
                                            ).getString(message.id.toString(), status)
                                        },
                                        fontSize = 12.sp,
                                        lineHeight = 16.sp,
                                        color = Color(0xFF808080)
                                    )
                                }
                                Text(
                                    text = if (message.sentByMe) "${message.time}  ✓✓" else message.time,
                                    fontSize = 11.sp,
                                    color = screenTextColor.copy(alpha = 0.66f),
                                    modifier = Modifier.padding(top = 5.dp)
                                )
                            }
                        }
                    }
                        }
                    }
                }

                if (newUnreadCount > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 12.dp)
                            .background(Color(0xFF159ED5), CircleShape)
                            .clickable {
                                newUnreadCount = 0
                                scrollScope.launch { scrollState.animateScrollTo(scrollState.maxValue) }
                            }
                            .padding(horizontal = 16.dp, vertical = 9.dp)
                    ) {
                        Text(
                            text = "↓ $newUnreadCount new messages",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 14.dp),
                horizontalArrangement = Arrangement.End
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.78f)
                        .background(Color(0xFFBDBDBD), outgoingShape)
                        .padding(start = 14.dp, end = 18.dp, top = 10.dp, bottom = 14.dp)
                ) {
                    if (draft.isEmpty()) {
                        Text(text = "write a message", color = Color(0xFF777777), fontSize = 16.sp)
                    }
                    BasicTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        modifier = Modifier.fillMaxWidth(),
                        textStyle = TextStyle(color = Color(0xFF202020), fontSize = 16.sp, lineHeight = 22.sp),
                        cursorBrush = androidx.compose.ui.graphics.SolidColor(Color(0xFF202020)),
                        maxLines = 4
                    )
                }
            }
        }
    }

    if (selectedImageUri != null) {
        Dialog(
            onDismissRequest = { selectedImageUri = null },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .clickable { selectedImageUri = null }
            ) {
                val fullImage = remember(selectedImageUri) {
                    runCatching {
                        context.contentResolver.openInputStream(selectedImageUri!!)?.use {
                            BitmapFactory.decodeStream(it)?.asImageBitmap()
                        }
                    }.getOrNull()
                }
                if (fullImage != null) {
                    Image(
                        bitmap = fullImage,
                        contentDescription = "Full-size received picture",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer(
                                scaleX = imageScale,
                                scaleY = imageScale,
                                translationX = imageOffsetX,
                                translationY = imageOffsetY
                            )
                            .transformable(imageTransformState)
                    )
                }
                IconButton(
                    onClick = { selectedImageUri = null },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                        .background(Color(0x66000000), CircleShape)
                ) {
                    androidx.compose.material3.Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close image viewer",
                        tint = Color.White
                    )
                }
            }
        }
    }

    if (diagnosticDialogText != null) {
        AlertDialog(
            onDismissRequest = { diagnosticDialogText = null },
            title = { Text("MMS diagnostic report") },
            text = {
                Text(
                    text = diagnosticDialogText.orEmpty(),
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = { diagnosticDialogText = null },
                    modifier = Modifier.border(1.dp, if (darkMode) Color.White else Color.Black, RoundedCornerShape(0.dp)),
                    colors = ButtonDefaults.textButtonColors(contentColor = if (darkMode) Color.White else Color.Black)
                ) { Text("CLOSE") }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("MMS diagnostic report", diagnosticDialogText.orEmpty()))
                        diagnosticDialogText = null
                        dialogMessage = "MMS diagnostic report copied to clipboard."
                    },
                    modifier = Modifier.border(1.dp, if (darkMode) Color.White else Color.Black, RoundedCornerShape(0.dp)),
                    colors = ButtonDefaults.textButtonColors(contentColor = if (darkMode) Color.White else Color.Black)
                ) { Text("COPY REPORT") }
            },
            shape = RoundedCornerShape(0.dp),
            containerColor = if (darkMode) Color(0xFF202020) else Color(0xFFE0E0E0),
            textContentColor = if (darkMode) Color.White else Color.Black,
            titleContentColor = if (darkMode) Color.White else Color.Black
        )
    }
    if (dialogMessage != null) {
        AlertDialog(
            onDismissRequest = { dialogMessage = null },
            confirmButton = {
                TextButton(
                    onClick = { dialogMessage = null },
                    modifier = Modifier.border(1.dp, if (darkMode) Color.White else Color.Black, RoundedCornerShape(0.dp)),
                    colors = ButtonDefaults.textButtonColors(contentColor = if (darkMode) Color.White else Color.Black)
                ) { Text(text = "OK") }
            },
            text = { Text(text = dialogMessage ?: "") },
            shape = RoundedCornerShape(0.dp),
            containerColor = if (darkMode) Color(0xFF202020) else Color(0xFFE0E0E0),
            textContentColor = if (darkMode) Color.White else Color.Black,
            titleContentColor = if (darkMode) Color.White else Color.Black
        )
    }
}

@Composable
private fun MainActionIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    tint: Color,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(54.dp)
            .border(width = 1.5.dp, color = tint.copy(alpha = 0.95f), shape = CircleShape)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = tint,
            modifier = Modifier.size(30.dp)
        )
    }
}

@Composable
private fun ConversationActionIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .size(54.dp)
            .border(
                width = 1.5.dp,
                color = Color.White.copy(alpha = if (enabled) 0.95f else 0.35f),
                shape = CircleShape
            )
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = Color.White.copy(alpha = if (enabled) 1f else 0.35f),
            modifier = Modifier.size(30.dp)
        )
    }
}

@Composable
private fun NewMessageScreen(
    onBack: () -> Unit,
    onStartConversation: (ConversationPreview) -> Unit
) {
    val context = LocalContext.current
    var recipient by remember { mutableStateOf("") }
    var selectedContactName by remember { mutableStateOf<String?>(null) }
    var dialogMessage by remember { mutableStateOf<String?>(null) }

    val contactPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val contactUri = result.data?.data
            if (contactUri != null) {
                runCatching {
                    context.contentResolver.query(
                        contactUri,
                        arrayOf(
                            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                            ContactsContract.CommonDataKinds.Phone.NUMBER
                        ),
                        null,
                        null,
                        null
                    )?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            val name = cursor.getString(0).orEmpty()
                            val number = cursor.getString(1).orEmpty()
                            name to number
                        } else null
                    }
                }.onSuccess { contact ->
                    if (contact != null && contact.second.isNotBlank()) {
                        selectedContactName = contact.first.ifBlank { null }
                        recipient = contact.second
                    } else {
                        dialogMessage = "That contact doesn't have a phone number."
                    }
                }.onFailure {
                    dialogMessage = "The selected contact couldn't be opened."
                }
            }
        }
    }

    fun continueToConversation() {
        val address = recipient.trim()
        if (address.isBlank()) {
            dialogMessage = "Enter a phone number or choose someone from your contacts."
            return
        }
        runCatching {
            val threadId = Telephony.Threads.getOrCreateThreadId(context, address)
            ConversationPreview(
                name = selectedContactName ?: address,
                message = "",
                time = "",
                threadId = threadId,
                address = address
            )
        }.onSuccess(onStartConversation)
            .onFailure {
                dialogMessage = "That phone number couldn't be used. Check it and try again."
            }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 24.dp, top = 22.dp, bottom = 20.dp)
        ) {
            Text(
                text = "MESSAGES",
                fontSize = 11.sp,
                letterSpacing = 2.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.62f)
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = "Back"
                    )
                }
                Text(
                    text = "new message",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Light,
                    letterSpacing = (-1).sp,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 20.dp)
        ) {
            Text(
                text = "TO",
                fontSize = 11.sp,
                letterSpacing = 1.5.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = recipient,
                onValueChange = {
                    recipient = it
                    selectedContactName = null
                },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Phone number") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
            )
            if (selectedContactName != null) {
                Text(
                    text = selectedContactName.orEmpty(),
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.62f),
                    modifier = Modifier.padding(start = 4.dp, top = 6.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            TextButton(
                onClick = {
                    contactPicker.launch(
                        Intent(
                            Intent.ACTION_PICK,
                            ContactsContract.CommonDataKinds.Phone.CONTENT_URI
                        )
                    )
                }
            ) {
                Text(
                    text = "CHOOSE FROM CONTACTS",
                    fontSize = 12.sp,
                    letterSpacing = 0.6.sp
                )
            }

            Spacer(modifier = Modifier.height(22.dp))
            Button(
                onClick = { continueToConversation() },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "CONTINUE",
                    fontSize = 12.sp,
                    letterSpacing = 1.sp
                )
            }
        }
    }

    if (dialogMessage != null) {
        AlertDialog(
            onDismissRequest = { dialogMessage = null },
            confirmButton = {
                TextButton(
                    onClick = { dialogMessage = null },
                    modifier = Modifier.border(1.dp, if (isSystemInDarkTheme()) Color.White else Color.Black, RoundedCornerShape(0.dp)),
                    colors = ButtonDefaults.textButtonColors(contentColor = if (isSystemInDarkTheme()) Color.White else Color.Black)
                ) {
                    Text("OK")
                }
            },
            text = { Text(dialogMessage.orEmpty()) },
            shape = RoundedCornerShape(0.dp),
            containerColor = if (isSystemInDarkTheme()) Color(0xFF202020) else Color(0xFFE0E0E0),
            textContentColor = if (isSystemInDarkTheme()) Color.White else Color.Black,
            titleContentColor = if (isSystemInDarkTheme()) Color.White else Color.Black
        )
    }
}

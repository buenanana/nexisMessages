package com.nexis.messages

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexis.messages.ui.theme.NexisMessagesTheme
import kotlinx.coroutines.launch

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
    var showCompose by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedConversation by remember { mutableStateOf<ConversationPreview?>(null) }

    when {
        selectedConversation != null -> ConversationDetailScreen(
            conversation = selectedConversation!!,
            onBack = { selectedConversation = null }
        )
        showCompose -> NewMessageScreen(onBack = { showCompose = false })
        else -> ConversationsScreen(
            selectedTab = selectedTab,
            onTabSelected = { selectedTab = it },
            onNewMessage = { showCompose = true },
            onOpenConversation = { selectedConversation = it }
        )
    }
}

@Composable
private fun ConversationsScreen(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    onNewMessage: () -> Unit,
    onOpenConversation: (ConversationPreview) -> Unit
) {
    val tabs = listOf("threads", "spam")
    val tabWidths = remember { mutableStateListOf(0, 0) }
    val conversations = remember { mutableStateListOf(*previewConversations.toTypedArray()) }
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

    val darkTheme = isSystemInDarkTheme()
    val appBarColor = if (darkTheme) Color(0xFF303030) else Color(0xFFE3E3E3)
    val appBarContent = if (darkTheme) Color.White else Color(0xFF202020)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            Column {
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
                                                conversations.indices.forEach { index ->
                                                    conversations[index] = conversations[index].copy(unreadCount = 0)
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

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .background(appBarColor)
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    IconButton(
                        onClick = {
                            menuExpanded = false
                            onNewMessage()
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "New message", tint = appBarContent)
                    }
                    IconButton(
                        onClick = {
                            searchOpen = !searchOpen
                            if (!searchOpen) searchQuery = ""
                            menuExpanded = false
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Default.Search, contentDescription = "Search conversations", tint = appBarContent)
                    }
                    IconButton(
                        onClick = {
                            selectionMode = !selectionMode
                            selectedConversations.clear()
                            menuExpanded = false
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Default.CheckBox, contentDescription = "Select conversations", tint = appBarContent)
                    }
                    Spacer(Modifier.weight(1f))
                    IconButton(
                        onClick = { menuExpanded = !menuExpanded },
                        modifier = Modifier.size(48.dp)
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
                modifier = Modifier.padding(start = 24.dp, top = 24.dp, bottom = 2.dp)
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(88.dp)
                    .clipToBounds()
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
                    onNewMessage = onNewMessage
                )
            }
        }
    }

    selectedMenuItem?.let { item ->
        AlertDialog(
            onDismissRequest = { selectedMenuItem = null },
            title = { Text(text = item, fontWeight = FontWeight.Light) },
            text = {
                Text("This section will be implemented as nexis Messages gains its messaging features.")
            },
            confirmButton = {
                TextButton(onClick = { selectedMenuItem = null }) {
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
    val spam: Boolean = false
)

private val previewConversations = listOf(
    ConversationPreview("Alex Morgan", "That sounds good, see you then.", "10:42 AM", 2),
    ConversationPreview("Jordan Lee", "You: I'll send it over later", "Yesterday"),
    ConversationPreview("Sam Taylor", "Are we still meeting tomorrow?", "Yesterday", 1),
    ConversationPreview("Unknown number", "Your delivery is on its way.", "Monday", spam = true),
    ConversationPreview("Casey", "Thanks! That helped a lot.", "Sunday")
)

@Composable
private fun ConversationListPage(
    selectedPage: Int,
    searchQuery: String,
    conversations: List<ConversationPreview>,
    selectionMode: Boolean,
    selectedConversations: List<String>,
    onConversationSelected: (String) -> Unit,
    onOpenConversation: (ConversationPreview) -> Unit,
    onNewMessage: () -> Unit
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
                    }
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
    onClick: () -> Unit
) {
    val textColor = MaterialTheme.colorScheme.onBackground
    val secondaryColor = textColor.copy(alpha = 0.58f)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = selectionMode, onClick = onClick)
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

private data class ConversationMessage(
    val text: String,
    val sentByMe: Boolean,
    val time: String
)

@Composable
private fun ConversationDetailScreen(
    conversation: ConversationPreview,
    onBack: () -> Unit
) {
    val messages = remember(conversation.name) {
        mutableStateListOf(
            ConversationMessage("Hey! How's it going?", false, "10:35 AM"),
            ConversationMessage("Pretty good! Just finished up.", true, "10:38 AM"),
            ConversationMessage(
                conversation.message.removePrefix("You: "),
                false,
                conversation.time
            )
        )
    }
    var draft by remember { mutableStateOf("") }
    val appBarColor = if (isSystemInDarkTheme()) Color(0xFF303030) else Color(0xFFE3E3E3)
    val appBarContent = if (isSystemInDarkTheme()) Color.White else Color(0xFF202020)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(appBarColor)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("text message") },
                    singleLine = false,
                    maxLines = 4
                )
                IconButton(
                    onClick = {
                        val message = draft.trim()
                        if (message.isNotEmpty()) {
                            messages.add(ConversationMessage(message, true, "Now"))
                            draft = ""
                        }
                    },
                    enabled = draft.isNotBlank(),
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        Icons.Default.Send,
                        contentDescription = "Send message",
                        tint = if (draft.isNotBlank()) appBarContent else appBarContent.copy(alpha = 0.35f)
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 24.dp, top = 12.dp, bottom = 18.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                    Text(
                        text = "MESSAGES",
                        fontSize = 11.sp,
                        letterSpacing = 2.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.62f)
                    )
                }
                Text(
                    text = conversation.name,
                    fontSize = 34.sp,
                    lineHeight = 40.sp,
                    letterSpacing = (-1).sp,
                    fontWeight = FontWeight.Light,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 8.dp, top = 2.dp)
                )
                Text(
                    text = "text message",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
                    modifier = Modifier.padding(start = 10.dp, top = 2.dp)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "TODAY",
                    fontSize = 10.sp,
                    letterSpacing = 1.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.48f),
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(bottom = 8.dp)
                )
                messages.forEach { message ->
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = if (message.sentByMe) Alignment.End else Alignment.Start
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.84f)
                                .background(
                                    if (message.sentByMe) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                                    else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f)
                                )
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = message.text,
                                fontSize = 16.sp,
                                lineHeight = 22.sp,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        Text(
                            text = message.time,
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.48f),
                            modifier = Modifier.padding(top = 4.dp, start = 4.dp, end = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NewMessageScreen(onBack: () -> Unit) {
    var recipient by remember { mutableStateOf("") }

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
                onValueChange = { recipient = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Name or phone number") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
            )
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = "Contact selection and message composition will be added with the messaging engine.",
                fontSize = 14.sp,
                lineHeight = 21.sp,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.62f)
            )
        }
    }
}

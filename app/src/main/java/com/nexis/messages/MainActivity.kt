package com.nexis.messages

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexis.messages.ui.theme.NexisMessagesTheme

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

    if (showCompose) {
        NewMessageScreen(onBack = { showCompose = false })
    } else {
        ConversationsScreen(
            selectedTab = selectedTab,
            onTabSelected = { selectedTab = it },
            onNewMessage = { showCompose = true }
        )
    }
}

@Composable
private fun ConversationsScreen(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    onNewMessage: () -> Unit
) {
    val tabs = listOf("all", "unread", "unknown")
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var menuExpanded by remember { mutableStateOf(false) }
    var selectedMenuItem by remember { mutableStateOf<String?>(null) }

    val appBarColor = if (MaterialTheme.colorScheme.background luminance() < 0.5f) {
        Color(0xFF303030)
    } else {
        Color(0xFFE3E3E3)
    }
    val appBarContent = if (MaterialTheme.colorScheme.background luminance() < 0.5f) {
        Color.White
    } else {
        Color(0xFF202020)
    }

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
                        listOf(
                            "settings",
                            "archived",
                            "scheduled",
                            "blocked numbers",
                            "about"
                        ).forEach { item ->
                            Text(
                                text = item,
                                color = appBarContent,
                                fontSize = 16.sp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        menuExpanded = false
                                        selectedMenuItem = item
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
                    horizontalArrangement = Arrangement.End
                ) {
                    IconButton(
                        onClick = {
                            searchOpen = !searchOpen
                            if (!searchOpen) searchQuery = ""
                            menuExpanded = false
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search conversations",
                            tint = appBarContent
                        )
                    }
                    IconButton(
                        onClick = {
                            menuExpanded = false
                            onNewMessage()
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "New message",
                            tint = appBarContent
                        )
                    }
                    IconButton(
                        onClick = { menuExpanded = !menuExpanded },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreHoriz,
                            contentDescription = if (menuExpanded) "Close menu" else "More options",
                            tint = appBarContent
                        )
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
                modifier = Modifier.padding(start = 24.dp, top = 24.dp, bottom = 18.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(bottom = 16.dp)
                    .animateContentSize()
            ) {
                tabs.forEachIndexed { index, label ->
                    val selected = selectedTab == index
                    Text(
                        text = label,
                        fontSize = if (selected) 36.sp else 32.sp,
                        lineHeight = 40.sp,
                        letterSpacing = (-1.2).sp,
                        fontWeight = FontWeight.Light,
                        color = MaterialTheme.colorScheme.onBackground.copy(
                            alpha = if (selected) 1f else 0.48f
                        ),
                        modifier = Modifier
                            .clickable { onTabSelected(index) }
                            .padding(start = if (index == 0) 24.dp else 22.dp, end = 2.dp)
                    )
                }
                Spacer(modifier = Modifier.width(24.dp))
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
                        text = when (selectedTab) {
                            1 -> "All caught up"
                            2 -> "No unknown senders"
                            else -> "No conversations yet"
                        },
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Light,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(9.dp))
                    Text(
                        text = when (selectedTab) {
                            1 -> "Unread messages will appear here."
                            2 -> "Messages from unfamiliar numbers will appear here."
                            else -> "Your messages will appear here once they're available."
                        },
                        fontSize = 14.sp,
                        lineHeight = 21.sp,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.60f)
                    )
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

    selectedMenuItem?.let { item ->
        AlertDialog(
            onDismissRequest = { selectedMenuItem = null },
            title = {
                Text(
                    text = item,
                    fontWeight = FontWeight.Light
                )
            },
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

private fun Color.luminance(): Float {
    val red = if (this.red <= 0.04045f) this.red / 12.92f else ((this.red + 0.055f) / 1.055f).toDouble().let { Math.pow(it, 2.4).toFloat() }
    val green = if (this.green <= 0.04045f) this.green / 12.92f else ((this.green + 0.055f) / 1.055f).toDouble().let { Math.pow(it, 2.4).toFloat() }
    val blue = if (this.blue <= 0.04045f) this.blue / 12.92f else ((this.blue + 0.055f) / 1.055f).toDouble().let { Math.pow(it, 2.4).toFloat() }
    return 0.2126f * red + 0.7152f * green + 0.0722f * blue
}

package eu.mrbali83.cleanergram

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Ink = Color(0xFF090A0E)
private val SurfaceDark = Color(0xFF171922)
private val Pink = Color(0xFFFF3978)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { CleanerGramApp() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CleanerGramApp() {
    var page by remember { mutableStateOf("Home") }
    MaterialTheme(colorScheme = darkColorScheme(primary = Pink, background = Ink, surface = SurfaceDark)) {
        Scaffold(
            containerColor = Ink,
            topBar = {
                TopAppBar(
                    title = { Text("CleanerGram", fontWeight = FontWeight.Bold) },
                    actions = {
                        IconButton(onClick = { page = "Messages" }) { Icon(Icons.Outlined.ChatBubbleOutline, "Messages") }
                        IconButton(onClick = { page = "Settings" }) { Icon(Icons.Outlined.Settings, "Settings") }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Ink, titleContentColor = Color.White, actionIconContentColor = Color.White)
                )
            },
            bottomBar = {
                NavigationBar(containerColor = SurfaceDark) {
                    listOf("Home", "Search", "Reels", "Profile").forEach { label ->
                        val icon = when(label) {
                            "Home" -> Icons.Outlined.Home
                            "Search" -> Icons.Outlined.Search
                            "Reels" -> Icons.Outlined.PlayCircle
                            else -> Icons.Outlined.Person
                        }
                        NavigationBarItem(selected = page == label, onClick = { page = label }, icon = { Icon(icon, label) }, label = { Text(label) })
                    }
                }
            }
        ) { padding ->
            when (page) {
                "Messages" -> MessagesScreen(Modifier.padding(padding))
                "Settings" -> SettingsScreen(Modifier.padding(padding))
                "Home" -> FeedScreen(Modifier.padding(padding))
                else -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    Text("$page\nComing in the next build", color = Color.White, fontSize = 20.sp)
                }
            }
        }
    }
}

@Composable
private fun SettingsScreen(modifier: Modifier = Modifier) {
    var updateMessage by remember { mutableStateOf("Update checking will be enabled in a future release.") }
    Column(modifier.fillMaxSize().padding(18.dp)) {
        Text("Settings", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(20.dp))
        Card(colors = CardDefaults.cardColors(containerColor = SurfaceDark), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp)) {
                Text("App updates", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                Text("CleanerGram 0.2.0", color = Color.LightGray)
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = { updateMessage = "The update service will be connected when the app is published in the MrBali83.eu store." }) {
                    Text("Check for updates")
                }
                Spacer(Modifier.height(6.dp))
                Text(updateMessage, color = Color.Gray, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun FeedScreen(modifier: Modifier = Modifier) {
    val stories = listOf("Your story", "Travel", "Cars", "Friends", "Explore")
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp)) {
        item { Text("Stories", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold) }
        item {
            Row(Modifier.fillMaxWidth().padding(vertical = 14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                stories.forEach { Text(it, color = Color.White, fontSize = 12.sp) }
            }
        }
        items(listOf("Welcome to CleanerGram", "A faster, cleaner social experience", "Your feed starts here")) { post ->
            Card(Modifier.fillMaxWidth().padding(bottom = 14.dp), colors = CardDefaults.cardColors(containerColor = SurfaceDark)) {
                Column(Modifier.padding(18.dp)) {
                    Text("MrBali83", color = Pink, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(12.dp))
                    Text(post, color = Color.White, fontSize = 18.sp)
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                        Text("♡ Like", color = Color.White)
                        Text("Comment", color = Color.White)
                        Text("Share", color = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun MessagesScreen(modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().padding(18.dp)) {
        Text("Messages", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))
        Text("Your private conversations will appear here.", color = Color.LightGray)
        Spacer(Modifier.height(8.dp))
        Text("Messaging is currently a local UI prototype; no external messages are sent.", color = Color.Gray, fontSize = 12.sp)
    }
}

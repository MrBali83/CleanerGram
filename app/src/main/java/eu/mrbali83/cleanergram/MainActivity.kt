package eu.mrbali83.cleanergram

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

private const val SUPABASE_URL = "https://cncvzoekquuegkclkbtg.supabase.co"
private const val SUPABASE_KEY = "sb_publishable_4ikqCCz5pf331tPYWErzHQ_bF-z99t4"
private val Ink = Color(0xFF090A0E)
private val SurfaceDark = Color(0xFF171922)
private val Pink = Color(0xFFFF3978)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { CleanerGramApp(applicationContext) }
    }
}

private suspend fun authRequest(path: String, payload: JSONObject): JSONObject = withContext(Dispatchers.IO) {
    val connection = (URL("$SUPABASE_URL/auth/v1/$path").openConnection() as HttpURLConnection).apply {
        requestMethod = "POST"
        connectTimeout = 15000
        readTimeout = 15000
        doOutput = true
        setRequestProperty("Content-Type", "application/json")
        setRequestProperty("apikey", SUPABASE_KEY)
    }
    try {
        connection.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
        val stream = if (connection.responseCode in 200..299) connection.inputStream else connection.errorStream
        val body = stream.bufferedReader().use { it.readText() }
        val result = if (body.isBlank()) JSONObject() else JSONObject(body)
        if (connection.responseCode !in 200..299) {
            throw IllegalStateException(result.optString("msg").ifBlank { result.optString("message").ifBlank { result.optString("error_description", "Authentication failed. Please try again.") } })
        }
        result
    } finally { connection.disconnect() }
}

@Composable
private fun CleanerGramApp(context: Context) {
    val prefs = remember { context.getSharedPreferences("cleanergram_auth", Context.MODE_PRIVATE) }
    var accessToken by remember { mutableStateOf(prefs.getString("access_token", null)) }
    var email by remember { mutableStateOf(prefs.getString("email", "") ?: "") }
    MaterialTheme(colorScheme = darkColorScheme(primary = Pink, background = Ink, surface = SurfaceDark)) {
        if (accessToken.isNullOrBlank()) {
            AuthScreen(onAuthenticated = { token, userEmail ->
                prefs.edit().putString("access_token", token).putString("email", userEmail).apply()
                accessToken = token
                email = userEmail
            })
        } else {
            SocialShell(email = email, onSignOut = {
                prefs.edit().clear().apply()
                accessToken = null
                email = ""
            })
        }
    }
}

@Composable
private fun AuthScreen(onAuthenticated: (String, String) -> Unit) {
    var isSignUp by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    Column(
        Modifier.fillMaxSize().padding(horizontal = 28.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("CleanerGram", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(if (isSignUp) "Create your account" else "Welcome back", color = Color.LightGray, fontSize = 16.sp)
        Spacer(Modifier.height(32.dp))
        OutlinedTextField(value = email, onValueChange = { email = it }, modifier = Modifier.fillMaxWidth(),
            label = { Text("Email") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email))
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(value = password, onValueChange = { password = it }, modifier = Modifier.fillMaxWidth(),
            label = { Text("Password") }, singleLine = true, visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password))
        Spacer(Modifier.height(18.dp))
        Button(
            onClick = {
                if (email.isBlank() || password.length < 6) {
                    message = "Enter a valid email and a password of at least 6 characters."
                } else {
                    busy = true
                    message = ""
                    scope.launch {
                        try {
                            val payload = JSONObject().put("email", email.trim()).put("password", password)
                            val result = authRequest(if (isSignUp) "signup" else "token?grant_type=password", payload)
                            val token = result.optString("access_token")
                            if (token.isNotBlank()) {
                                onAuthenticated(token, email.trim())
                            } else {
                                message = "Account created. Check your email to confirm it, then sign in."
                                isSignUp = false
                            }
                        } catch (e: Exception) {
                            message = e.message ?: "Could not connect. Check your internet connection."
                        } finally { busy = false }
                    }
                }
            },
            modifier = Modifier.fillMaxWidth().height(52.dp),
            enabled = !busy
        ) { Text(if (busy) "Please wait…" else if (isSignUp) "Create account" else "Log in") }
        TextButton(onClick = { isSignUp = !isSignUp; message = "" }, enabled = !busy) {
            Text(if (isSignUp) "Already have an account? Log in" else "New here? Create an account")
        }
        if (message.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            Text(message, color = if (message.startsWith("Account created")) Color(0xFF8EE6A0) else Color(0xFFFF8B8B), fontSize = 13.sp)
        }
        Spacer(Modifier.height(22.dp))
        Text("Your account is secured by Supabase Authentication.", color = Color.Gray, fontSize = 11.sp)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SocialShell(email: String, onSignOut: () -> Unit) {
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
                "Settings" -> SettingsScreen(Modifier.padding(padding), email, onSignOut)
                "Home" -> FeedScreen(Modifier.padding(padding), email)
                "Profile" -> ProfileScreen(Modifier.padding(padding), email, onSignOut)
                else -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    Text("$page\nComing in the next build", color = Color.White, fontSize = 20.sp)
                }
            }
        }
    }
}

@Composable
private fun SettingsScreen(modifier: Modifier = Modifier, email: String, onSignOut: () -> Unit) {
    Column(modifier.fillMaxSize().padding(18.dp)) {
        Text("Settings", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(20.dp))
        Card(colors = CardDefaults.cardColors(containerColor = SurfaceDark), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text("Account", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                Text("Signed in as", color = Color.Gray, fontSize = 12.sp)
                Text(email, color = Color.LightGray)
                Spacer(Modifier.height(12.dp))
                OutlinedButton(onClick = onSignOut) { Text("Log out") }
            }
        }
        Spacer(Modifier.height(16.dp))
        Card(colors = CardDefaults.cardColors(containerColor = SurfaceDark), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text("About CleanerGram", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                Text("A cleaner social experience. CleanerGram is being built around user accounts, profiles, sharing and an ad-conscious feed.", color = Color.LightGray, fontSize = 14.sp)
                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = Color.DarkGray)
                Spacer(Modifier.height(10.dp))
                Text("Version", color = Color.Gray, fontSize = 12.sp)
                Text(BuildConfig.VERSION_NAME, color = Color.White)
                Spacer(Modifier.height(8.dp))
                Text("Build number", color = Color.Gray, fontSize = 12.sp)
                Text(BuildConfig.VERSION_CODE.toString(), color = Color.White)
                Spacer(Modifier.height(8.dp))
                Text("Application ID", color = Color.Gray, fontSize = 12.sp)
                Text(BuildConfig.APPLICATION_ID, color = Color.LightGray, fontSize = 12.sp)
                Spacer(Modifier.height(8.dp))
                Text("Platform", color = Color.Gray, fontSize = 12.sp)
                Text("Android", color = Color.LightGray)
            }
        }
    }
}

@Composable
private fun ProfileScreen(modifier: Modifier = Modifier, email: String, onSignOut: () -> Unit) {
    Column(modifier.fillMaxSize().padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(30.dp))
        Text("Your profile", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))
        Text(email, color = Color.LightGray)
        Spacer(Modifier.height(24.dp))
        OutlinedButton(onClick = onSignOut) { Text("Log out") }
    }
}

@Composable
private fun FeedScreen(modifier: Modifier = Modifier, email: String) {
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
                    Text(email.substringBefore("@"), color = Pink, fontWeight = FontWeight.Bold)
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
        Text("Messaging will be connected in a future update.", color = Color.LightGray)
    }
}

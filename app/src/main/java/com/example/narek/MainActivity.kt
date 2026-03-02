package com.example.narek

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import kotlinx.coroutines.*
import kotlinx.serialization.json.Json


// Функция debounce из Задания 3
fun <T> CoroutineScope.debounce(
    waitMs: Long = 500L,
    destinationFunction: suspend (T) -> Unit
): (T) -> Unit {
    var debounceJob: Job? = null
    return { param: T ->
        debounceJob?.cancel()
        debounceJob = launch {
            delay(waitMs)
            destinationFunction(param)
        }
    }
}

// Состояние UI для Задания 4
data class PostUiState(
    val post: Post,
    val avatarUrl: String? = null,
    val comments: List<Comment>? = null,
    val isLoading: Boolean = true,
    val error: String? = null
)

// --- MAIN ACTIVITY ---

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    MainScreenSelector()
                }
            }
        }
    }
}

// --- ЭКРАН С ВЫБОРОМ ЗАДАНИЯ ---

@Composable
fun MainScreenSelector() {
    // Состояние для переключения между экранами
    var currentScreen by remember { mutableStateOf("Task4") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 50.dp) // Отступ 50 dp сверху, чтобы не наезжало на камеру
    ) {
        // Верхняя панель с кнопками
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            Button(
                onClick = { currentScreen = "Task3" },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (currentScreen == "Task3") MaterialTheme.colorScheme.primary else Color.Gray
                )
            ) {
                Text("Задание 3 (GitHub)")
            }
            Button(
                onClick = { currentScreen = "Task4" },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (currentScreen == "Task4") MaterialTheme.colorScheme.primary else Color.Gray
                )
            ) {
                Text("Задание 4 (Лента)")
            }
        }

        Divider()

        // Отображение выбранного экрана
        if (currentScreen == "Task3") {
            GithubSearchScreen()
        } else {
            SocialFeedScreen()
        }
    }
}

// --- ЗАДАНИЕ 3: ПОИСК GITHUB ---

@Composable
fun GithubSearchScreen() {
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    var searchText by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var searchResults by remember { mutableStateOf<List<Repo>>(emptyList()) }
    var allRepos by remember { mutableStateOf<List<Repo>>(emptyList()) }

    LaunchedEffect(Unit) {
        val deferredRepos = async(Dispatchers.IO) {
            try {
                val jsonString = context.assets.open("github_repos.json").bufferedReader().use { it.readText() }
                Json { ignoreUnknownKeys = true }.decodeFromString<List<Repo>>(jsonString)
            } catch (e: Exception) {
                emptyList()
            }
        }
        allRepos = deferredRepos.await()
    }

    val performSearch = remember {
        coroutineScope.debounce<String>(waitMs = 1000L) { query ->
            if (query.isBlank()) {
                searchResults = emptyList()
                isLoading = false
                return@debounce
            }
            isLoading = true
            val results = withContext(Dispatchers.IO) {
                delay(1500)
                allRepos.filter {
                    it.fullName.contains(query, ignoreCase = true) ||
                            it.description.contains(query, ignoreCase = true)
                }
            }
            searchResults = results
            isLoading = false
        }
    }

    Column(modifier = Modifier.padding(16.dp)) {
        OutlinedTextField(
            value = searchText,
            onValueChange = { newText ->
                searchText = newText
                performSearch(newText)
            },
            label = { Text("Поиск репозиториев") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (isLoading) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
        }

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(searchResults) { repo ->
                Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(text = repo.fullName, style = MaterialTheme.typography.titleMedium)
                        Text(text = repo.description, style = MaterialTheme.typography.bodyMedium)
                        Text(text = "⭐ ${repo.stargazersCount} | Язык: ${repo.language ?: "-"}")
                    }
                }
            }
        }
    }
}

// --- ЗАДАНИЕ 4: СОЦИАЛЬНАЯ ЛЕНТА ---

@Composable
fun SocialFeedScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var parentJob by remember { mutableStateOf<Job?>(null) }
    var postsState by remember { mutableStateOf<List<PostUiState>>(emptyList()) }

    fun loadData() {
        parentJob?.cancel()
        parentJob = scope.launch {
            try {
                val postsJson = context.assets.open("social_posts.json").bufferedReader().use { it.readText() }
                val commentsJson = context.assets.open("comments.json").bufferedReader().use { it.readText() }

                val rawPosts = Json { ignoreUnknownKeys = true }.decodeFromString<List<Post>>(postsJson)
                val allComments = Json { ignoreUnknownKeys = true }.decodeFromString<List<Comment>>(commentsJson)

                postsState = rawPosts.map { PostUiState(post = it, isLoading = true) }

                supervisorScope {
                    postsState.forEachIndexed { index, currentState ->
                        launch {
                            try {
                                delay((500..2000).random().toLong())
                                val avatarDeferred = async {
                                    delay(1000)
                                    currentState.post.avatarUrl
                                }
                                val commentsDeferred = async {
                                    delay(1500)
                                    allComments.filter { it.postId == currentState.post.id }
                                }
                                val avatar = avatarDeferred.await()
                                val comments = commentsDeferred.await()

                                postsState = postsState.toMutableList().also { list ->
                                    list[index] = currentState.copy(isLoading = false, avatarUrl = avatar, comments = comments)
                                }
                            } catch (e: Exception) {
                                postsState = postsState.toMutableList().also { list ->
                                    list[index] = currentState.copy(isLoading = false, error = "Ошибка: ${e.message}")
                                }
                            }
                        }
                    }
                }
            } catch (e: CancellationException) {
            } catch (e: Exception) {
            }
        }
    }

    LaunchedEffect(Unit) { loadData() }

    Column(modifier = Modifier.padding(16.dp)) {
        Button(onClick = { loadData() }, modifier = Modifier.fillMaxWidth()) {
            Text("Обновить ленту")
        }
        Spacer(modifier = Modifier.height(8.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(postsState) { item -> PostCard(item) }
        }
    }
}

@Composable
fun PostCard(state: PostUiState) {
    Card(modifier = Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(4.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (state.isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(40.dp))
                } else if (state.error != null || state.avatarUrl == null) {
                    Box(modifier = Modifier.size(40.dp).background(Color.Gray, CircleShape))
                } else {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current).data(state.avatarUrl).crossfade(true).build(),
                        contentDescription = "Avatar",
                        modifier = Modifier.size(40.dp).clip(CircleShape)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(text = state.post.title, style = MaterialTheme.typography.titleMedium)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = state.post.body)
            Spacer(modifier = Modifier.height(12.dp))
            Divider()
            if (state.isLoading) {
                Text("Загрузка комментариев...", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
            } else if (state.error != null) {
                Text("Не удалось загрузить данные", color = Color.Red)
            } else {
                state.comments?.forEach { comment ->
                    Text(text = "${comment.name}: ${comment.body}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
    }
}
package com.cl0udly.r34client

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.Card
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import kotlinx.coroutines.launch

enum class Tab { SEARCH, SETTINGS, PROFILE }

@Composable
fun R34App() {
    var tab by remember { mutableStateOf(Tab.SEARCH) }
    var apiKey by remember { mutableStateOf("") }
    var userId by remember { mutableStateOf("") }
    var mediaRows by remember { mutableIntStateOf(4) }
    val context = LocalContext.current
    val safeInsets = WindowInsets.safeDrawing
    MaterialTheme(colorScheme = darkColorScheme()) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(safeInsets.asPaddingValues())
        ) {
        Row(
            Modifier.fillMaxWidth().padding(8.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Tab.values().forEach { t ->
                TextButton(onClick = { tab = t }) {
                    Text(
                        when (t) {
                            Tab.SEARCH -> "Поиск"
                            Tab.SETTINGS -> "Настройки"
                            Tab.PROFILE -> "Профиль"
                        }
                    )
                }
            }
        }
        when (tab) {
            Tab.SEARCH -> SearchScreen(
                apiKey = apiKey,
                userId = userId,
                mediaRows = mediaRows
            )
            Tab.SETTINGS -> SettingsScreen(
                apiKey = apiKey,
                userId = userId,
                mediaRows = mediaRows,
                onApiChanged = { k, u -> apiKey = k; userId = u },
                onOpenAccount = {
                    context.startActivity(
                        Intent(
                            Intent.ACTION_VIEW,
                            Uri.parse("https://rule34.xxx/index.php?page=account&s=options")
                        )
                    )
                },
                onOpenProfile = {
                    context.startActivity(
                        Intent(
                            Intent.ACTION_VIEW,
                            Uri.parse("https://rule34.xxx/index.php?page=account&s=profile&id=6394026")
                        )
                    )
                }
            )
            Tab.PROFILE -> ProfileScreen()
        }
        }
    }
}

@Composable
fun SearchScreen(apiKey: String?, userId: String?, mediaRows: Int) {
    var query by remember { mutableStateOf("") }
    var exclude by remember { mutableStateOf("") }
    var posts by remember { mutableStateOf<List<Post>>(emptyList()) }
    var pid by remember { mutableStateOf<Long?>(null) }
    val scope = rememberCoroutineScope()

    if (apiKey.isNullOrBlank() || userId.isNullOrBlank()) {
        Box(
            Modifier
                .fillMaxSize()
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("Сначала настройте API ключ в разделе «Настройки»")
        }
        return
    }

    fun searchNow() {
        scope.launch {
            val result = Rule34Client.filterExclude(
                Rule34Client.fetchPosts(query, exclude, 100, null),
                exclude
            )
            posts = result
            pid = result.lastOrNull()?.id
        }
    }

    fun loadMore() {
        scope.launch {
            val result = Rule34Client.filterExclude(
                Rule34Client.fetchPosts(query, exclude, 100, pid),
                exclude
            )
            posts = posts + result
            pid = result.lastOrNull()?.id
        }
    }

    Column(Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text("Запрос (теги через пробел)") }
        )
        OutlinedTextField(
            value = exclude,
            onValueChange = { exclude = it },
            label = { Text("Исключить теги") }
        )
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Button(onClick = { searchNow() }) {
                Text("Найти")
            }
            if (posts.isNotEmpty()) {
                Button(onClick = { loadMore() }) {
                    Text("Загрузить ещё")
                }
            }
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(mediaRows.coerceAtLeast(1)),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f).padding(8.dp)
        ) {
            items(posts) { post ->
                PostCard(post = post)
            }
        }
    }
}

@Composable
fun PostCard(post: Post) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(160.dp)
            .padding(4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalArrangement = Arrangement.Center
        ) {
            if (post.previewUrl != null) {
                // Простая заглушка вместо AsyncImage, чтобы избежать сетевых ошибок
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Превью: " + (post.previewUrl?.take(40) ?: "—"))
                }
            }
            Text(
                text = post.tags.joinToString(" "),
                modifier = Modifier.padding(top = 4.dp),
                fontSize = 12.sp
            )
            Text(
                text = "Рейтинг: ${post.rating}",
                modifier = Modifier.padding(top = 2.dp),
                fontSize = 12.sp
            )
            if (post.score != null) {
                Text(
                    text = "Оценка: ${post.score}",
                    modifier = Modifier.padding(top = 2.dp),
                    fontSize = 12.sp
                )
            }
            if (post.fileUrl != null) {
                Button(
                    onClick = {
                        val ctx = LocalContext.current
                        ctx.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse(post.fileUrl!!))
                        )
                    },
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Text("Скачать")
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    apiKey: String?,
    userId: String?,
    mediaRows: Int,
    onApiChanged: (String, String) -> Unit,
    onOpenAccount: () -> Unit,
    onOpenProfile: () -> Unit
) {
    var key by remember { mutableStateOf(apiKey ?: "") }
    var id by remember { mutableStateOf(userId ?: "") }
    var rows by remember { mutableIntStateOf(mediaRows) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        OutlinedTextField(key, onValueChange = { key = it }, label = { Text("API ключ") })
        OutlinedTextField(id, onValueChange = { id = it }, label = { Text("ID пользователя") })
        Text("Медиа в строке: $rows")
        Slider(
            value = rows.toFloat(),
            onValueChange = { rows = it.toInt() },
            valueRange = 1f..10f
        )
        Button(onClick = { onApiChanged(key, id) }) {
            Text("Сохранить")
        }
        Button(onClick = onOpenAccount) {
            Text("Открыть страницу аккаунта")
        }
        Button(onClick = onOpenProfile) {
            Text("Открыть страницу профиля")
        }
    }
}

@Composable
fun ProfileScreen() {
    val context = LocalContext.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            "Профиль пользователя",
            modifier = Modifier.align(Alignment.Center),
            fontSize = 20.sp
        )
        Button(
            onClick = {
                context.startActivity(
                    Intent(
                        Intent.ACTION_VIEW,
                        Uri.parse("https://rule34.xxx/index.php?page=account&s=profile&id=6394026")
                    )
                )
            },
            modifier = Modifier.align(Alignment.Center)
        ) {
            Text("Открыть профиль")
        }
    }
}

package org.delcom.pam_p5_ifs23034.ui.screens.todos

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import coil.compose.AsyncImage
import kotlinx.coroutines.flow.distinctUntilChanged
import org.delcom.pam_p5_ifs23034.R
import org.delcom.pam_p5_ifs23034.helper.ConstHelper
import org.delcom.pam_p5_ifs23034.helper.RouteHelper
import org.delcom.pam_p5_ifs23034.helper.ToolsHelper
import org.delcom.pam_p5_ifs23034.network.todos.data.ResponseTodoData
import org.delcom.pam_p5_ifs23034.ui.components.BottomNavComponent
import org.delcom.pam_p5_ifs23034.ui.components.LoadingUI
import org.delcom.pam_p5_ifs23034.ui.components.TopAppBarComponent
import org.delcom.pam_p5_ifs23034.ui.components.TopAppBarMenuItem
import org.delcom.pam_p5_ifs23034.ui.viewmodels.AuthLogoutUIState
import org.delcom.pam_p5_ifs23034.ui.viewmodels.AuthUIState
import org.delcom.pam_p5_ifs23034.ui.viewmodels.AuthViewModel
import org.delcom.pam_p5_ifs23034.ui.viewmodels.TodoViewModel
import org.delcom.pam_p5_ifs23034.ui.viewmodels.TodosUIState

@Composable
fun TodosScreen(
    navController: NavHostController,
    authViewModel: AuthViewModel,
    todoViewModel: TodoViewModel
) {
    val uiStateAuth by authViewModel.uiState.collectAsState()
    val uiStateTodo by todoViewModel.uiState.collectAsState()

    var isLoading by remember { mutableStateOf(false) }
    var isLoadingMore by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf(TextFieldValue("")) }
    var filterIsDone by remember { mutableStateOf<Boolean?>(null) }
    var filterUrgency by remember { mutableStateOf<String?>(null) }

    var todos by remember { mutableStateOf<List<ResponseTodoData>>(emptyList()) }
    var hasMore by remember { mutableStateOf(false) }
    var authToken by remember { mutableStateOf<String?>(null) }

    fun fetchTodosData(reset: Boolean = true) {
        if (reset) isLoading = true
        authToken = (uiStateAuth.auth as AuthUIState.Success).data.authToken
        if (reset) {
            todoViewModel.getAllTodos(authToken ?: "", searchQuery.text.ifEmpty { null }, filterIsDone, filterUrgency)
        } else {
            isLoadingMore = true
            todoViewModel.loadMoreTodos(authToken ?: "")
        }
    }

    LaunchedEffect(Unit) {
        isLoading = true
        if (uiStateAuth.auth !is AuthUIState.Success) {
            RouteHelper.to(navController, ConstHelper.RouteNames.Home.path, true)
            return@LaunchedEffect
        }
        fetchTodosData()
    }

    LaunchedEffect(uiStateTodo.todos) {
        if (uiStateTodo.todos !is TodosUIState.Loading) {
            isLoading = false
            isLoadingMore = false
            todos = if (uiStateTodo.todos is TodosUIState.Success) {
                hasMore = (uiStateTodo.todos as TodosUIState.Success).hasMore
                (uiStateTodo.todos as TodosUIState.Success).data
            } else emptyList()
        }
    }

    fun onLogout(token: String) {
        isLoading = true
        authViewModel.logout(token)
    }

    LaunchedEffect(uiStateAuth.authLogout) {
        if (uiStateAuth.authLogout !is AuthLogoutUIState.Loading) {
            RouteHelper.to(navController, ConstHelper.RouteNames.AuthLogin.path, true)
        }
    }

    if (isLoading) {
        LoadingUI()
        return
    }

    val menuItems = listOf(
        TopAppBarMenuItem(text = "Profile", icon = Icons.Filled.Person, route = ConstHelper.RouteNames.Profile.path),
        TopAppBarMenuItem(
            text = "Logout",
            icon = Icons.AutoMirrored.Filled.Logout,
            route = null,
            onClick = { onLogout(authToken ?: "") }
        )
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopAppBarComponent(
            navController = navController,
            title = "Todos",
            showBackButton = false,
            customMenuItems = menuItems,
            withSearch = true,
            searchQuery = searchQuery,
            onSearchQueryChange = { searchQuery = it },
            onSearchAction = { fetchTodosData() }
        )

        // ── Filter section ────────────────────────────────────
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Status filter — scrollable row
            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = filterIsDone == null,
                        onClick = { filterIsDone = null; fetchTodosData() },
                        label = { Text("Semua") }
                    )
                }
                item {
                    FilterChip(
                        selected = filterIsDone == false,
                        onClick = { filterIsDone = false; fetchTodosData() },
                        label = { Text("Belum") }
                    )
                }
                item {
                    FilterChip(
                        selected = filterIsDone == true,
                        onClick = { filterIsDone = true; fetchTodosData() },
                        label = { Text("Selesai") }
                    )
                }
            }

            // Urgency filter — scrollable row
            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = filterUrgency == null,
                        onClick = { filterUrgency = null; fetchTodosData() },
                        label = { Text("Semua Urgensi") }
                    )
                }
                item {
                    FilterChip(
                        selected = filterUrgency == "High",
                        onClick = { filterUrgency = "High"; fetchTodosData() },
                        label = { Text("🔴 High") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFFFFDAD6)
                        )
                    )
                }
                item {
                    FilterChip(
                        selected = filterUrgency == "Medium",
                        onClick = { filterUrgency = "Medium"; fetchTodosData() },
                        label = { Text("🟡 Medium") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFFFFF3CD)
                        )
                    )
                }
                item {
                    FilterChip(
                        selected = filterUrgency == "Low",
                        onClick = { filterUrgency = "Low"; fetchTodosData() },
                        label = { Text("🟢 Low") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFFD4EDDA)
                        )
                    )
                }
            }
        }

        Box(modifier = Modifier.weight(1f)) {
            TodosUI(
                todos = todos,
                hasMore = hasMore,
                isLoadingMore = isLoadingMore,
                onOpen = { todoId -> RouteHelper.to(navController, "todos/$todoId") },
                onLoadMore = { fetchTodosData(reset = false) }
            )

            FloatingActionButton(
                onClick = { RouteHelper.to(navController, ConstHelper.RouteNames.TodosAdd.path) },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = "Tambah Todo")
            }
        }

        BottomNavComponent(navController = navController)
    }
}

@Composable
fun TodosUI(
    todos: List<ResponseTodoData>,
    hasMore: Boolean,
    isLoadingMore: Boolean,
    onOpen: (String) -> Unit,
    onLoadMore: () -> Unit
) {
    val listState = rememberLazyListState()

    val reachedBottom by remember {
        derivedStateOf {
            val lastVisibleItem = listState.layoutInfo.visibleItemsInfo.lastOrNull()
            lastVisibleItem != null && lastVisibleItem.index >= listState.layoutInfo.totalItemsCount - 2
        }
    }

    LaunchedEffect(listState) {
        snapshotFlow { reachedBottom }
            .distinctUntilChanged()
            .collect { atBottom ->
                if (atBottom && hasMore && !isLoadingMore) {
                    onLoadMore()
                }
            }
    }

    if (todos.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("📭", fontSize = 52.sp)
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Belum ada todo",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Ketuk + untuk menambahkan",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                )
            }
        }
        return
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        items(todos) { todo ->
            TodoItemUI(todo, onOpen)
        }

        if (isLoadingMore) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 2.dp)
                }
            }
        }

        if (!hasMore && todos.isNotEmpty()) {
            item {
                Text(
                    text = "— Semua data telah dimuat —",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp)
                )
            }
        }
    }
}

@Composable
fun TodoItemUI(
    todo: ResponseTodoData,
    onOpen: (String) -> Unit
) {
    val urgencyColor = when (todo.urgency) {
        "High"   -> Color(0xFFFFDAD6)
        "Medium" -> Color(0xFFFFF3CD)
        else     -> Color(0xFFD4EDDA)
    }
    val urgencyTextColor = when (todo.urgency) {
        "High"   -> Color(0xFF8B0000)
        "Medium" -> Color(0xFF7A5000)
        else     -> Color(0xFF155724)
    }
    val urgencyAccent = when (todo.urgency) {
        "High"   -> Color(0xFFE53935)
        "Medium" -> Color(0xFFFB8C00)
        else     -> Color(0xFF43A047)
    }
    val urgencyEmoji = when (todo.urgency) {
        "High"   -> "🔴"
        "Medium" -> "🟡"
        else     -> "🟢"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(elevation = 2.dp, shape = RoundedCornerShape(16.dp))
            .clickable { onOpen(todo.id) },
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(0.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            // Urgency accent bar on the left
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .height(90.dp)
                    .background(urgencyAccent)
            )

            // Cover image
            AsyncImage(
                model = ToolsHelper.getTodoImage(todo.id, todo.updatedAt),
                contentDescription = todo.title,
                placeholder = painterResource(R.drawable.img_placeholder),
                error = painterResource(R.drawable.img_placeholder),
                modifier = Modifier
                    .padding(10.dp)
                    .size(70.dp)
                    .clip(RoundedCornerShape(12.dp)),
                contentScale = ContentScale.Crop
            )

            // Content
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(top = 12.dp, end = 12.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = todo.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = todo.description,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(2.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    // Status badge
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (todo.isDone) MaterialTheme.colorScheme.secondaryContainer
                                else MaterialTheme.colorScheme.tertiaryContainer
                            )
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (todo.isDone) "✅ Selesai" else "⏳ Belum",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (todo.isDone)
                                MaterialTheme.colorScheme.onSecondaryContainer
                            else
                                MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }

                    // Urgency badge
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(urgencyColor)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "$urgencyEmoji ${todo.urgency}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = urgencyTextColor
                        )
                    }
                }
            }
        }
    }
}
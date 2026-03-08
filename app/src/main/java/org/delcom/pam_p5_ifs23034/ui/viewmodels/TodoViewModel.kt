package org.delcom.pam_p5_ifs23034.ui.viewmodels

import androidx.annotation.Keep
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.MultipartBody
import org.delcom.pam_p5_ifs23034.network.todos.data.RequestTodo
import org.delcom.pam_p5_ifs23034.network.todos.data.RequestUserAbout
import org.delcom.pam_p5_ifs23034.network.todos.data.RequestUserChange
import org.delcom.pam_p5_ifs23034.network.todos.data.RequestUserChangePassword
import org.delcom.pam_p5_ifs23034.network.todos.data.ResponseTodoData
import org.delcom.pam_p5_ifs23034.network.todos.data.ResponseTodoSummary
import org.delcom.pam_p5_ifs23034.network.todos.data.ResponseUserData
import org.delcom.pam_p5_ifs23034.network.todos.service.ITodoRepository
import javax.inject.Inject

sealed interface ProfileUIState {
    data class Success(val data: ResponseUserData) : ProfileUIState
    data class Error(val message: String) : ProfileUIState
    object Loading : ProfileUIState
}

sealed interface TodoSummaryUIState {
    data class Success(val data: ResponseTodoSummary) : TodoSummaryUIState
    data class Error(val message: String) : TodoSummaryUIState
    object Loading : TodoSummaryUIState
}

sealed interface TodosUIState {
    data class Success(val data: List<ResponseTodoData>, val hasMore: Boolean = false) : TodosUIState
    data class Error(val message: String) : TodosUIState
    object Loading : TodosUIState
}

sealed interface TodoUIState {
    data class Success(val data: ResponseTodoData) : TodoUIState
    data class Error(val message: String) : TodoUIState
    object Loading : TodoUIState
}

sealed interface TodoActionUIState {
    data class Success(val message: String) : TodoActionUIState
    data class Error(val message: String) : TodoActionUIState
    object Loading : TodoActionUIState
}

data class UIStateTodo(
    val profile: ProfileUIState = ProfileUIState.Loading,
    val todoSummary: TodoSummaryUIState = TodoSummaryUIState.Loading,
    val todos: TodosUIState = TodosUIState.Loading,
    var todo: TodoUIState = TodoUIState.Loading,
    var todoAdd: TodoActionUIState = TodoActionUIState.Loading,
    var todoChange: TodoActionUIState = TodoActionUIState.Loading,
    var todoDelete: TodoActionUIState = TodoActionUIState.Loading,
    var todoChangeCover: TodoActionUIState = TodoActionUIState.Loading,
    var profileUpdate: TodoActionUIState = TodoActionUIState.Loading,
    var profilePasswordUpdate: TodoActionUIState = TodoActionUIState.Loading,
    var profilePhotoUpdate: TodoActionUIState = TodoActionUIState.Loading,
    var profileAboutUpdate: TodoActionUIState = TodoActionUIState.Loading,
)

@HiltViewModel
@Keep
class TodoViewModel @Inject constructor(
    private val repository: ITodoRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(UIStateTodo())
    val uiState = _uiState.asStateFlow()

    // Pagination state
    private var currentPage = 1
    private var currentSearch: String? = null
    private var currentIsDone: Boolean? = null
    private var currentUrgency: String? = null
    private var accumulatedTodos = mutableListOf<ResponseTodoData>()

    fun getProfile(authToken: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(profile = ProfileUIState.Loading) }
            _uiState.update { state ->
                val tmpState = runCatching { repository.getUserMe(authToken) }.fold(
                    onSuccess = {
                        if (it.status == "success") ProfileUIState.Success(it.data!!.user)
                        else ProfileUIState.Error(it.message)
                    },
                    onFailure = { ProfileUIState.Error(it.message ?: "Unknown error") }
                )
                state.copy(profile = tmpState)
            }
        }
    }

    fun getTodoSummary(authToken: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(todoSummary = TodoSummaryUIState.Loading) }
            _uiState.update { state ->
                val tmpState = runCatching { repository.getTodosSummary(authToken) }.fold(
                    onSuccess = {
                        if (it.status == "success" && it.data != null) TodoSummaryUIState.Success(it.data)
                        else TodoSummaryUIState.Error(it.message)
                    },
                    onFailure = { TodoSummaryUIState.Error(it.message ?: "Unknown error") }
                )
                state.copy(todoSummary = tmpState)
            }
        }
    }

    // Load first page (reset)
    fun getAllTodos(
        authToken: String,
        search: String? = null,
        isDone: Boolean? = null,
        urgency: String? = null
    ) {
        currentPage = 1
        currentSearch = search
        currentIsDone = isDone
        currentUrgency = urgency
        accumulatedTodos.clear()

        viewModelScope.launch {
            _uiState.update { it.copy(todos = TodosUIState.Loading) }
            _uiState.update { state ->
                val tmpState = runCatching {
                    repository.getTodos(authToken, search, isDone, urgency, 1, 10)
                }.fold(
                    onSuccess = {
                        if (it.status == "success" && it.data != null) {
                            accumulatedTodos.addAll(it.data.items)
                            val hasMore = it.data.page < it.data.totalPages
                            if (hasMore) currentPage = 2
                            TodosUIState.Success(accumulatedTodos.toList(), hasMore)
                        } else {
                            TodosUIState.Error(it.message)
                        }
                    },
                    onFailure = { TodosUIState.Error(it.message ?: "Unknown error") }
                )
                state.copy(todos = tmpState)
            }
        }
    }

    // Load next page (append)
    fun loadMoreTodos(authToken: String) {
        viewModelScope.launch {
            val result = runCatching {
                repository.getTodos(authToken, currentSearch, currentIsDone, currentUrgency, currentPage, 10)
            }.fold(
                onSuccess = {
                    if (it.status == "success" && it.data != null) {
                        accumulatedTodos.addAll(it.data.items)
                        val hasMore = it.data.page < it.data.totalPages
                        if (hasMore) currentPage++
                        TodosUIState.Success(accumulatedTodos.toList(), hasMore)
                    } else {
                        _uiState.value.todos // keep current
                    }
                },
                onFailure = { _uiState.value.todos }
            )
            _uiState.update { it.copy(todos = result) }
        }
    }

    fun postTodo(authToken: String, title: String, description: String, urgency: String = "Low") {
        viewModelScope.launch {
            _uiState.update { it.copy(todoAdd = TodoActionUIState.Loading) }
            _uiState.update { state ->
                val tmpState = runCatching {
                    repository.postTodo(authToken, RequestTodo(title = title, description = description, urgency = urgency))
                }.fold(
                    onSuccess = {
                        if (it.status == "success") TodoActionUIState.Success(it.message)
                        else TodoActionUIState.Error(it.message)
                    },
                    onFailure = { TodoActionUIState.Error(it.message ?: "Unknown error") }
                )
                state.copy(todoAdd = tmpState)
            }
        }
    }

    fun getTodoById(authToken: String, todoId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(todo = TodoUIState.Loading) }
            _uiState.update { state ->
                val tmpState = runCatching { repository.getTodoById(authToken, todoId) }.fold(
                    onSuccess = {
                        if (it.status == "success") TodoUIState.Success(it.data!!.todo)
                        else TodoUIState.Error(it.message)
                    },
                    onFailure = { TodoUIState.Error(it.message ?: "Unknown error") }
                )
                state.copy(todo = tmpState)
            }
        }
    }

    fun putTodo(authToken: String, todoId: String, title: String, description: String, isDone: Boolean, urgency: String = "Low") {
        viewModelScope.launch {
            _uiState.update { it.copy(todoChange = TodoActionUIState.Loading) }
            _uiState.update { state ->
                val tmpState = runCatching {
                    repository.putTodo(authToken, todoId, RequestTodo(title = title, description = description, isDone = isDone, urgency = urgency))
                }.fold(
                    onSuccess = {
                        if (it.status == "success") TodoActionUIState.Success(it.message)
                        else TodoActionUIState.Error(it.message)
                    },
                    onFailure = { TodoActionUIState.Error(it.message ?: "Unknown error") }
                )
                state.copy(todoChange = tmpState)
            }
        }
    }

    fun putTodoCover(authToken: String, todoId: String, file: MultipartBody.Part) {
        viewModelScope.launch {
            _uiState.update { it.copy(todoChangeCover = TodoActionUIState.Loading) }
            _uiState.update { state ->
                val tmpState = runCatching { repository.putTodoCover(authToken, todoId, file) }.fold(
                    onSuccess = {
                        if (it.status == "success") TodoActionUIState.Success(it.message)
                        else TodoActionUIState.Error(it.message)
                    },
                    onFailure = { TodoActionUIState.Error(it.message ?: "Unknown error") }
                )
                state.copy(todoChangeCover = tmpState)
            }
        }
    }

    fun deleteTodo(authToken: String, todoId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(todoDelete = TodoActionUIState.Loading) }
            _uiState.update { state ->
                val tmpState = runCatching { repository.deleteTodo(authToken, todoId) }.fold(
                    onSuccess = {
                        if (it.status == "success") TodoActionUIState.Success(it.message)
                        else TodoActionUIState.Error(it.message)
                    },
                    onFailure = { TodoActionUIState.Error(it.message ?: "Unknown error") }
                )
                state.copy(todoDelete = tmpState)
            }
        }
    }

    fun putUserMe(authToken: String, name: String, username: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(profileUpdate = TodoActionUIState.Loading) }
            _uiState.update { state ->
                val tmpState = runCatching {
                    repository.putUserMe(authToken, RequestUserChange(name = name, username = username))
                }.fold(
                    onSuccess = {
                        if (it.status == "success") TodoActionUIState.Success(it.message)
                        else TodoActionUIState.Error(it.message)
                    },
                    onFailure = { TodoActionUIState.Error(it.message ?: "Unknown error") }
                )
                state.copy(profileUpdate = tmpState)
            }
        }
    }

    fun putUserMePassword(authToken: String, password: String, newPassword: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(profilePasswordUpdate = TodoActionUIState.Loading) }
            _uiState.update { state ->
                val tmpState = runCatching {
                    repository.putUserMePassword(authToken, RequestUserChangePassword(newPassword = newPassword, password = password))
                }.fold(
                    onSuccess = {
                        if (it.status == "success") TodoActionUIState.Success(it.message)
                        else TodoActionUIState.Error(it.message)
                    },
                    onFailure = { TodoActionUIState.Error(it.message ?: "Unknown error") }
                )
                state.copy(profilePasswordUpdate = tmpState)
            }
        }
    }

    fun putUserMePhoto(authToken: String, file: MultipartBody.Part) {
        viewModelScope.launch {
            _uiState.update { it.copy(profilePhotoUpdate = TodoActionUIState.Loading) }
            _uiState.update { state ->
                val tmpState = runCatching {
                    repository.putUserMePhoto(authToken, file)
                }.fold(
                    onSuccess = {
                        if (it.status == "success") TodoActionUIState.Success(it.message)
                        else TodoActionUIState.Error(it.message)
                    },
                    onFailure = { TodoActionUIState.Error(it.message ?: "Unknown error") }
                )
                state.copy(profilePhotoUpdate = tmpState)
            }
        }
    }

    fun putUserMeAbout(authToken: String, about: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(profileAboutUpdate = TodoActionUIState.Loading) }
            _uiState.update { state ->
                val tmpState = runCatching {
                    repository.putUserMeAbout(authToken, RequestUserAbout(about = about))
                }.fold(
                    onSuccess = {
                        if (it.status == "success") TodoActionUIState.Success(it.message)
                        else TodoActionUIState.Error(it.message)
                    },
                    onFailure = { TodoActionUIState.Error(it.message ?: "Unknown error") }
                )
                state.copy(profileAboutUpdate = tmpState)
            }
        }
    }
}
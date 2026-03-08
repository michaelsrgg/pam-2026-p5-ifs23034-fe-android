package org.delcom.pam_p5_ifs23034.network.todos.data

import kotlinx.serialization.Serializable

@Serializable
data class ResponseTodos(
    val todos: List<ResponseTodoData>
)

@Serializable
data class ResponseTodosPaginated(
    val items: List<ResponseTodoData>,
    val total: Int,
    val page: Int,
    val perPage: Int,
    val totalPages: Int
)

@Serializable
data class ResponseTodo(
    val todo: ResponseTodoData
)

@Serializable
data class ResponseTodoData(
    val id: String = "",
    val userId: String = "",
    val title: String,
    val description: String,
    val isDone: Boolean = false,
    val urgency: String = "Low",
    val cover: String? = null,
    val createdAt: String = "",
    var updatedAt: String = ""
)

@Serializable
data class ResponseTodoAdd(
    val todoId: String
)

@Serializable
data class ResponseTodoSummary(
    val total: Int,
    val done: Int,
    val notDone: Int
)
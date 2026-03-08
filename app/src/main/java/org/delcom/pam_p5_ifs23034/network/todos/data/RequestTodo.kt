package org.delcom.pam_p5_ifs23034.network.todos.data

import kotlinx.serialization.Serializable

@Serializable
data class RequestTodo(
    val title: String,
    val description: String,
    val isDone: Boolean = false,
    val urgency: String = "Low"
)

@Serializable
data class RequestUserAbout(
    val about: String
)
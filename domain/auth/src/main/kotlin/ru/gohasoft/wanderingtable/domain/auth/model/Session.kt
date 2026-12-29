package ru.gohasoft.wanderingtable.domain.auth.model

import ru.gohasoft.wanderingtable.domain.user.model.User

data class Session(
    val user: User
)

package ru.gohasoft.wanderingtable.feature.main.fake

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import ru.gohasoft.wanderingtable.core.domain.Result
import ru.gohasoft.wanderingtable.core.domain.model.Session
import ru.gohasoft.wanderingtable.core.domain.model.user.User
import ru.gohasoft.wanderingtable.core.domain.repository.AuthRepository

internal class FakeAuthRepository : AuthRepository {

    var getSessionResult: Result<Session> = Result.Success(null)
    var logOutResult: Result<Unit> = Result.Success(Unit)
    var logOutCallCount = 0
    val passwordChanges = mutableListOf<Pair<String, String>>()
    var passwordResult: Result<Unit> = Result.Success(Unit)
    var deleteCalls = 0
    var deletion: Flow<Result<Unit>> = flowOf(Result.Success(Unit))

    override fun changePassword(currentPassword: String, newPassword: String): Flow<Result<Unit>> {
        passwordChanges += currentPassword to newPassword
        return flowOf(passwordResult)
    }

    override fun deleteAccount(): Flow<Result<Unit>> {
        deleteCalls++
        return deletion
    }

    override fun signUp(name: String, email: String, password: String): Flow<Result<User>> =
        flowOf(Result.Success(null))

    override fun logIn(email: String, password: String): Flow<Result<Session>> =
        flowOf(Result.Success(null))

    override fun logOut(): Flow<Result<Unit>> {
        logOutCallCount++
        return flowOf(logOutResult)
    }

    override fun requestPasswordReset(email: String): Flow<Result<Unit>> =
        flowOf(Result.Success(Unit))

    override fun verifyPasswordResetCode(email: String, code: String): Flow<Result<String>> =
        flowOf(Result.Success("reset-token"))

    override fun resetPassword(resetToken: String, newPassword: String): Flow<Result<Unit>> =
        flowOf(Result.Success(Unit))

    override fun getSession(): Flow<Result<Session>> = flowOf(getSessionResult)
}

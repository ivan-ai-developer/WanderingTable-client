package ru.gohasoft.wanderingtable.data.notification.remote

import javax.inject.Inject
import ru.gohasoft.wanderingtable.core.data.datasource.withErrorHandling
import ru.gohasoft.wanderingtable.data.notification.remote.api.DevicesApi
import ru.gohasoft.wanderingtable.data.notification.remote.dto.DeviceTokenRequestDto

internal class RemoteDataSource @Inject constructor(
    private val devicesApi: DevicesApi,
) {

    /** The echoed device record carries nothing the app needs — only the round trip matters. */
    suspend fun registerDevice(token: String) {
        withErrorHandling { devicesApi.register(DeviceTokenRequestDto(token)) }
    }

    suspend fun unregisterDevice(token: String) =
        withErrorHandling { devicesApi.unregister(DeviceTokenRequestDto(token)) }
}

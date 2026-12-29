package ru.gohasoft.wanderingtable.data.notification.local

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.gohasoft.wanderingtable.core.deeplink.DeepLink
import ru.gohasoft.wanderingtable.data.notification.local.dbo.NotificationDbo
import ru.gohasoft.wanderingtable.data.notification.local.dbo.NotificationSettingsDbo
import ru.gohasoft.wanderingtable.data.notification.mapper.toNotification

class NotificationStorageTest {
    @Test
    fun redeliveryMovesToFrontAndLogoutKeepsDevicePreferences() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val db = Room.inMemoryDatabaseBuilder(context, NotificationDatabase::class.java).build()
        val job = SupervisorJob()
        val file = File(context.cacheDir, "test-${System.nanoTime()}.preferences_pb")
        val store = PreferenceDataStoreFactory.create(scope = CoroutineScope(job + Dispatchers.IO)) { file }
        val local = LocalDataSource(store, db.notifications())
        try {
            val row = NotificationDbo("a", "Title", "Body", 0, false, "NEWS",
                deepLink = "wanderingtable://events/e1")
            local.addNotification(row)
            local.addNotification(row.copy(id = "b", createdAtEpochMillis = 100))
            local.addNotification(row.copy(title = "Updated"))
            local.markAsRead("a")
            val rows = local.getNotifications().first()
            assertEquals(listOf("a", "b"), rows.map { it.id })
            assertEquals("Updated", rows.first().title)
            assertEquals(DeepLink.Event("e1"), rows.first().toNotification().deepLink)
            assertEquals(listOf(true, false), rows.map { it.isRead })
            assertEquals(NotificationSettingsDbo(), local.getSettings().first())
            val prefs = NotificationSettingsDbo(false, false, false, false, setOf("g"), setOf("h"))
            local.saveSettings(prefs)
            local.clear()
            assertTrue(local.getNotifications().first().isEmpty())
            assertEquals(prefs, local.getSettings().first())
        } finally {
            db.close()
            job.cancelAndJoin()
            file.delete()
        }
    }
}

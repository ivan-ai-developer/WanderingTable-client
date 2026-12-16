package ru.gohasoft.wanderingtable

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import ru.gohasoft.wanderingtable.data.notification.push.PushChannels

@HiltAndroidApp
class WanderingTableApp : Application() {
    override fun onCreate() {
        super.onCreate()
        PushChannels.createDefault(this)
    }
}

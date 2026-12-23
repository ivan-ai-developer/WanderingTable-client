package ru.gohasoft.wanderingtable.feature.main

import javax.inject.Qualifier

/** The version name of the installed application, supplied by the app module. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class AppVersionName

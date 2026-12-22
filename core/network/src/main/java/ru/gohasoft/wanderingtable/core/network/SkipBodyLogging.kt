package ru.gohasoft.wanderingtable.core.network

/** Keep uploads out of the debug HTTP log, even when binary data travels inside JSON. */
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
annotation class SkipBodyLogging

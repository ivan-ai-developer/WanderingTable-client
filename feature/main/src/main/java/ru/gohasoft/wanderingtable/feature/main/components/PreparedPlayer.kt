package ru.gohasoft.wanderingtable.feature.main.components

import ru.gohasoft.wanderingtable.core.remotecompose.RemoteDocument

// A completed decode with no document is a failure, distinct from a pending player.
internal class PreparedPlayer(val document: RemoteDocument?)

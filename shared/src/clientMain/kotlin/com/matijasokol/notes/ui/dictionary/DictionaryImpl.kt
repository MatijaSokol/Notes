package com.matijasokol.notes.ui.dictionary

import notes.shared.generated.resources.Res
import notes.shared.generated.resources.allStringResources

class DictionaryImpl : Dictionary {

    override suspend fun getString(resKey: String): String = Res.allStringResources[resKey]
        ?.let { stringRes -> org.jetbrains.compose.resources.getString(stringRes) }
        ?: ""

    override suspend fun getString(
        resKey: String,
        vararg args: Any,
    ): String = Res.allStringResources[resKey]
        ?.let { stringRes -> org.jetbrains.compose.resources.getString(resource = stringRes, formatArgs = args) }
        ?: ""
}

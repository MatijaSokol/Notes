package com.matijasokol.notes.test.fakes

import com.matijasokol.notes.ui.dictionary.Dictionary

/**
 * Returns the resource key it is asked for, so tests can expect e.g. `Res.string.error_network.key` instead of the
 * translated text.
 */
class DictionaryFake : Dictionary {

    override suspend fun getString(resKey: String): String = resKey

    override suspend fun getString(resKey: String, vararg args: Any): String = resKey
}

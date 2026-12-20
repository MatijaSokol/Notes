package com.matijasokol.notes.test.fakes

import com.matijasokol.notes.domain.UUIDProvider
import kotlin.uuid.Uuid

/** Returns predictable UUIDs: `00000000-0000-0000-0000-000000000001`, `...0002`, and so on. */
class UUIDProviderFake : UUIDProvider {

    private var counter = 0L

    override fun generate(): Uuid = Uuid.fromLongs(mostSignificantBits = 0L, leastSignificantBits = ++counter)

    override fun generateValue(): String = generate().toString()
}

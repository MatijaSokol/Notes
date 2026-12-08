package com.matijasokol.notes.di

import com.matijasokol.notes.ui.components.Toast
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.module

actual val composeAppPlatformModule = module {
    factoryOf(::Toast)
}

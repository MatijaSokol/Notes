package com.matijasokol.notes.test.models

import com.matijasokol.notes.domain.auth.AuthUser

fun authUser(email: String?): AuthUser = AuthUser(uid = "uid", displayName = null, email = email, photoURL = null)

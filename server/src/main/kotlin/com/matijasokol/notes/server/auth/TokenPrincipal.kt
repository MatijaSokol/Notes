package com.matijasokol.notes.server.auth

import com.google.firebase.auth.FirebaseToken

data class TokenPrincipal(val token: FirebaseToken)

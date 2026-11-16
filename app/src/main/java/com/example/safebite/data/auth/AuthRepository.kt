package com.example.safebite.data.auth

import com.example.safebite.data.supabase.supabase
import com.example.safebite.model.UserRole
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import kotlinx.serialization.Serializable

@Serializable
data class UserProfile(
    val id: String,
    val name: String,
    val role: String,
    val status: String
) {
    fun toUserRole(): UserRole =
        if (role == "manager") UserRole.MANAGER else UserRole.STAFF
}

class AuthRepository {

    suspend fun login(email: String, password: String): UserProfile {
        supabase.auth.signInWith(Email) {
            this.email = email
            this.password = password
        }
        return loadProfile()
    }

    // Called when the app starts, so users stay logged in
    suspend fun loadCurrentProfile(): UserProfile? {
        supabase.auth.awaitInitialization()
        if (supabase.auth.currentSessionOrNull() == null) return null
        return try {
            loadProfile()
        } catch (e: Exception) {
            null
        }
    }

    private suspend fun loadProfile(): UserProfile {
        val uid = supabase.auth.currentUserOrNull()?.id
            ?: throw IllegalStateException("Not logged in")

        val profile = supabase.from("profiles")
            .select(columns = Columns.list("id", "name", "role", "status")) {
                filter { eq("id", uid) }
            }
            .decodeSingleOrNull<UserProfile>()

        if (profile == null) {
            supabase.auth.signOut()
            throw IllegalStateException("No profile found for this account")
        }
        if (profile.status != "active") {
            supabase.auth.signOut()
            throw IllegalStateException("This account is deactivated")
        }
        return profile
    }

    suspend fun sendPasswordReset(email: String) {
        supabase.auth.resetPasswordForEmail(email)
    }

    suspend fun logout() {
        supabase.auth.signOut()
    }
}
package com.example.safebite.data.auth

import com.example.safebite.data.supabase.supabase
import com.example.safebite.model.UserRole
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.postgrest.from
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class UserProfile(
    val id: String,
    val name: String,
    val email: String? = null,
    val role: String,
    val status: String,
    @SerialName("ic_number") val icNumber: String? = null,
    val phone: String? = null,
    @SerialName("work_area") val workArea: String? = null,
    @SerialName("must_change_password") val mustChangePassword: Boolean = false,
    @SerialName("created_at") val createdAt: String? = null
) {
    fun toUserRole(): UserRole =
        if (role == "manager") UserRole.MANAGER else UserRole.STAFF
}

@Serializable
private data class MustChangeUpdate(
    @SerialName("must_change_password") val mustChangePassword: Boolean
)

@Serializable
private data class OwnProfileUpdate(val name: String, val phone: String)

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

    suspend fun loadProfile(): UserProfile {
        val uid = supabase.auth.currentUserOrNull()?.id
            ?: throw IllegalStateException("Not logged in")

        val profile = supabase.from("profiles")
            .select { filter { eq("id", uid) } }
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

    /** Normal password change: checks the current password first by signing in again. */
    suspend fun changePassword(email: String, currentPassword: String, newPassword: String) {
        try {
            supabase.auth.signInWith(Email) {
                this.email = email
                this.password = currentPassword
            }
        } catch (e: Exception) {
            throw IllegalArgumentException("Current password is wrong")
        }
        supabase.auth.updateUser { password = newPassword }
    }

    /** First login: replace the default password and clear the flag. */
    suspend fun setFirstPassword(userId: String, newPassword: String) {
        supabase.auth.updateUser { password = newPassword }
        supabase.from("profiles").update(MustChangeUpdate(false)) {
            filter { eq("id", userId) }
        }
    }

    /** Users can edit only their own name and phone. Role and status are not touched. */
    suspend fun updateOwnProfile(userId: String, name: String, phone: String) {
        supabase.from("profiles").update(OwnProfileUpdate(name, phone)) {
            filter { eq("id", userId) }
        }
    }

    suspend fun logout() {
        supabase.auth.signOut()
    }
}
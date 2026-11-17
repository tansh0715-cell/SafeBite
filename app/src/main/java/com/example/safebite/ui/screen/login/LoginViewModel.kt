package com.example.safebite.ui.screen.login

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.safebite.data.auth.AuthRepository
import com.example.safebite.data.auth.UserProfile
import io.github.jan.supabase.auth.exception.AuthRestException
import io.github.jan.supabase.exceptions.HttpRequestException
import kotlinx.coroutines.launch

class LoginViewModel : ViewModel() {
    private val repo = AuthRepository()

    var email by mutableStateOf("")
    var password by mutableStateOf("")
    var isLoading by mutableStateOf(false)
    var errorMessage by mutableStateOf<String?>(null)
    var infoMessage by mutableStateOf<String?>(null)

    fun login(onSuccess: (UserProfile) -> Unit) {
        if (email.isBlank() || password.isBlank()) {
            errorMessage = "Please enter your email and password"
            return
        }
        viewModelScope.launch {
            isLoading = true
            errorMessage = null
            infoMessage = null
            try {
                val profile = repo.login(email.trim(), password)
                password = ""   // clear password after login
                onSuccess(profile)
            } catch (e: HttpRequestException) {
                errorMessage = "No internet connection"
            } catch (e: AuthRestException) {
                errorMessage = "Wrong email or password"
            } catch (e: Exception) {
                errorMessage = e.message ?: "Something went wrong"
            }
            isLoading = false
        }
    }

    fun forgotPassword() {
        if (email.isBlank()) {
            errorMessage = "Type your email first, then tap Forgot password"
            return
        }
        viewModelScope.launch {
            errorMessage = null
            try {
                repo.sendPasswordReset(email.trim())
                infoMessage = "If this email has an account, a reset link was sent"
            } catch (e: Exception) {
                errorMessage = "Could not send the reset email"
            }
        }
    }
}
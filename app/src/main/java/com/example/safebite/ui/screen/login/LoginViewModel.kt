package com.example.safebite.ui.screen.login

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.safebite.data.auth.AuthRepository
import com.example.safebite.model.UserProfile
import io.github.jan.supabase.auth.exception.AuthRestException
import io.github.jan.supabase.exceptions.HttpRequestException
import kotlinx.coroutines.launch

class LoginViewModel : ViewModel() {
    private val repo = AuthRepository()

    var email by mutableStateOf("")
    var password by mutableStateOf("")
    var isLoading by mutableStateOf(false)
    var errorMessage by mutableStateOf<String?>(null)

    fun login(onSuccess: (UserProfile) -> Unit) {
        if (email.isBlank() || password.isBlank()) {
            errorMessage = "Please enter your email and password"
            return
        }
        viewModelScope.launch {
            isLoading = true
            errorMessage = null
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
}
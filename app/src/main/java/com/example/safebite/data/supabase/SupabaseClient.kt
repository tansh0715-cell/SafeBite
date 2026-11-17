package com.example.safebite.data.supabase

import com.example.safebite.BuildConfig
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.storage.Storage

val supabase = createSupabaseClient(
    supabaseUrl = BuildConfig.SUPABASE_URL,
    supabaseKey = BuildConfig.SUPABASE_KEY
) {
    install(Auth)
    install(Postgrest)
    install(Storage)
}

/**
 * A second, temporary client used only when the manager creates a staff account.
 * It does not save its session, so signing up the new staff member
 * does not log the manager out of the main client.
 */
fun createSignUpClient(): SupabaseClient = createSupabaseClient(
    supabaseUrl = BuildConfig.SUPABASE_URL,
    supabaseKey = BuildConfig.SUPABASE_KEY
) {
    install(Auth) {
        autoLoadFromStorage = false
        autoSaveToStorage = false
        alwaysAutoRefresh = false
    }
}
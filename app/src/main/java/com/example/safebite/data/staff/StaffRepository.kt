package com.example.safebite.data.staff

import com.example.safebite.data.supabase.createSignUpClient
import com.example.safebite.data.supabase.supabase
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class StaffProfile(
    val id: String,
    val name: String,
    val email: String? = null,
    val role: String,
    val status: String,
    @SerialName("ic_number") val icNumber: String? = null,
    val phone: String? = null,
    @SerialName("work_area") val workArea: String? = null,
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
private data class StaffEdit(
    val name: String,
    val phone: String,
    @SerialName("work_area") val workArea: String
)

@Serializable
private data class StatusUpdate(val status: String)

@Serializable
private data class NewProfile(
    val id: String,
    val name: String,
    val email: String,
    val role: String,
    val status: String,
    @SerialName("ic_number") val icNumber: String,
    val phone: String,
    @SerialName("work_area") val workArea: String,
    @SerialName("must_change_password") val mustChangePassword: Boolean
)

@Serializable
private data class TaskRow(
    @SerialName("staff_id") val staffId: String? = null,
    @SerialName("task_status") val taskStatus: String? = null
)

data class TaskCount(val completed: Int = 0, val pending: Int = 0)

val WORK_AREAS = listOf("Kitchen", "Food Prep", "Storage", "Front Counter", "Dining Area")

/**
 * Name of the cleaning task table made by the Cleaning Schedule module.
 * Change this if your teammate uses a different table name.
 */
private const val CLEANING_TASK_TABLE = "cleaning_tasks"

class StaffRepository {

    /** All staff (not managers), sorted by name. */
    suspend fun getStaffList(): List<StaffProfile> =
        supabase.from("profiles").select {
            filter { eq("role", "staff") }
            order("name", Order.ASCENDING)
        }.decodeList()

    suspend fun getStaff(id: String): StaffProfile =
        supabase.from("profiles").select {
            filter { eq("id", id) }
        }.decodeSingle()

    suspend fun updateStaff(id: String, name: String, phone: String, workArea: String) {
        supabase.from("profiles").update(StaffEdit(name, phone, workArea)) {
            filter { eq("id", id) }
        }
    }

    suspend fun setStatus(id: String, status: String) {
        supabase.from("profiles").update(StatusUpdate(status)) {
            filter { eq("id", id) }
        }
    }

    /** Returns (emailExists, icExists). */
    suspend fun findDuplicates(email: String, ic: String): Pair<Boolean, Boolean> {
        val all = supabase.from("profiles").select().decodeList<StaffProfile>()
        val emailExists = all.any { it.email.equals(email, ignoreCase = true) }
        val icExists = all.any { it.icNumber == ic }
        return emailExists to icExists
    }

    /**
     * Creates the login account (email + IC as default password) and the profile row.
     * Uses a temporary client so the manager stays logged in.
     */
    suspend fun createStaff(name: String, ic: String, email: String, phone: String, workArea: String) {
        val signUpClient = createSignUpClient()
        val newUserId: String
        try {
            val info = signUpClient.auth.signUpWith(Email) {
                this.email = email
                this.password = ic
            }
            newUserId = info?.id
                ?: signUpClient.auth.currentUserOrNull()?.id
                ?: throw IllegalStateException("Could not create the login account")
            runCatching { signUpClient.auth.signOut() }
        } finally {
            runCatching { signUpClient.close() }
        }

        supabase.from("profiles").insert(
            NewProfile(
                id = newUserId,
                name = name,
                email = email,
                role = "staff",
                status = "active",
                icNumber = ic,
                phone = phone,
                workArea = workArea,
                mustChangePassword = true
            )
        )
    }

    /**
     * Completed and pending cleaning tasks per staff id.
     * Throws if the cleaning task table does not exist yet.
     */
    suspend fun getTaskCounts(): Map<String, TaskCount> {
        val rows = supabase.from(CLEANING_TASK_TABLE).select().decodeList<TaskRow>()
        return rows.filter { it.staffId != null }
            .groupBy { it.staffId!! }
            .mapValues { (_, tasks) ->
                TaskCount(
                    completed = tasks.count { it.taskStatus.equals("completed", ignoreCase = true) },
                    pending = tasks.count { !it.taskStatus.equals("completed", ignoreCase = true) }
                )
            }
    }
}

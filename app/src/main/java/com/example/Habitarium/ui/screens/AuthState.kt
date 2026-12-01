package com.example.Habitarium.ui.screens

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.Habitarium.R
import com.example.Habitarium.data.auth.SessionManager
import com.example.Habitarium.data.model.AuthResponse
import com.example.Habitarium.data.repository.AuthRepository
import kotlinx.coroutines.launch
import org.json.JSONObject
import retrofit2.HttpException
import java.io.IOException

class AuthState @JvmOverloads constructor(
    application: Application,
    private val repository: AuthRepository = AuthRepository()
) : AndroidViewModel(application) {

    var isLoggedIn by mutableStateOf(SessionManager.isLoggedIn())
        private set
    var userName by mutableStateOf(SessionManager.name)
        private set
    var userEmail by mutableStateOf(SessionManager.email)
        private set
    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    fun login(email: String, password: String) = authenticate {
        repository.login(email, password)
    }

    fun register(name: String, email: String, password: String) = authenticate {
        repository.register(name, email, password)
    }

    fun logout() {
        SessionManager.clear()
        userName = ""
        userEmail = ""
        isLoggedIn = false
    }

    fun clearError() {
        error = null
    }

    private fun authenticate(call: suspend () -> AuthResponse) {
        if (loading) return
        loading = true
        error = null
        viewModelScope.launch {
            try {
                val response = call()
                SessionManager.save(response.token, response.name, response.email)
                userName = response.name
                userEmail = response.email
                isLoggedIn = true
            } catch (e: HttpException) {
                error = messageFor(e)
            } catch (e: IOException) {
                error = string(R.string.auth_error_connection)
            } finally {
                loading = false
            }
        }
    }

    private fun messageFor(e: HttpException): String {
        val fromServer = try {
            JSONObject(e.response()?.errorBody()?.string().orEmpty()).optString("message")
        } catch (_: Exception) {
            ""
        }
        return when {
            fromServer.isNotBlank() -> fromServer
            e.code() == 400 -> string(R.string.auth_error_invalid_data)
            e.code() == 401 -> string(R.string.auth_error_credentials)
            else -> string(R.string.auth_error_server, e.code())
        }
    }

    private fun string(id: Int, vararg args: Any): String =
        getApplication<Application>().getString(id, *args)
}

package com.example.Habitarium.data.repository

import com.example.Habitarium.data.model.AuthResponse
import com.example.Habitarium.data.model.LoginRequest
import com.example.Habitarium.data.model.RegisterRequest
import com.example.Habitarium.data.network.HabitariumApiService
import com.example.Habitarium.data.network.RetrofitInstance

/** Chamadas de autenticação à API. Isola a camada de rede do estado da interface. */
class AuthRepository(
    private val api: HabitariumApiService = RetrofitInstance.api
) {
    suspend fun login(email: String, password: String): AuthResponse =
        api.login(LoginRequest(email.trim(), password))

    suspend fun register(name: String, email: String, password: String): AuthResponse =
        api.register(RegisterRequest(name.trim(), email.trim(), password))
}

package com.example.Habitarium.data.repository

import com.example.Habitarium.data.model.toProduct
import com.example.Habitarium.data.network.HabitariumApiService
import com.example.Habitarium.data.network.RetrofitInstance
import com.example.Habitarium.ui.theme.Product

/** Acesso ao catálogo de materiais. Isola a camada de rede do estado da interface. */
class MaterialRepository(
    private val api: HabitariumApiService = RetrofitInstance.api
) {
    suspend fun getProducts(): List<Product> = api.getMaterials().map { it.toProduct() }
}

package com.example.Habitarium.ui.screens

import android.app.Application
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.Habitarium.BuildConfig
import com.example.Habitarium.R
import com.example.Habitarium.data.repository.MaterialRepository
import com.example.Habitarium.ui.theme.Product
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.json.JSONObject

sealed interface CatalogLoadState {
    data object Loading : CatalogLoadState
    data object Success : CatalogLoadState
    data class Error(val message: String) : CatalogLoadState
}

class CatalogState @JvmOverloads constructor(
    application: Application,
    private val repository: MaterialRepository = MaterialRepository()
) : AndroidViewModel(application) {
    private val preferences = application.getSharedPreferences("habitarium_catalog", 0)
    private val quantities = mutableStateMapOf<String, Int>()
    private val selectedIds = mutableStateListOf<String>()

    // Produtos vindos da API
    var products by mutableStateOf<List<Product>>(emptyList())
        private set
    var loadState by mutableStateOf<CatalogLoadState>(CatalogLoadState.Loading)
        private set

    val categories get() = listOf(ALL_CATEGORIES) + categoryGroups.filter { group ->
        products.any { categoryGroupOf(it.category) == group }
    }
    val budgetProducts get() = products.filter { (quantities[it.id] ?: 0) > 0 }
    val comparedProducts get() = products.filter { it.id in selectedIds }

    init {
        val saved = runCatching { JSONObject(preferences.getString("quantities", "{}") ?: "{}") }
            .getOrDefault(JSONObject())
        saved.keys().forEach { id ->
            val quantity = saved.optInt(id, 0).coerceIn(0, 999)
            if (quantity > 0) quantities[id] = quantity
        }
        selectedIds.addAll(preferences.getStringSet("comparison", emptySet()).orEmpty().take(3))
        loadCatalog()
    }

    fun loadCatalog() {
        loadState = CatalogLoadState.Loading
        viewModelScope.launch {
            loadState = try {
                val result = repository.getProducts()
                if (BuildConfig.DEBUG) Log.d(TAG, "API respondeu com ${result.size} itens")
                products = result
                selectedIds.retainAll(products.map { it.id }.toSet())
                persist()
                CatalogLoadState.Success
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (BuildConfig.DEBUG) {
                    Log.e(TAG, "Falha ao carregar: ${e::class.simpleName} - ${e.message}", e)
                }
                CatalogLoadState.Error(string(R.string.catalog_load_error))
            }
        }
    }

    fun quantity(id: String) = quantities[id] ?: 0
    fun add(product: Product) {
        quantities[product.id] = (quantity(product.id) + 1).coerceAtMost(999)
        persist()
    }
    fun remove(id: String) { quantities.remove(id); persist() }
    fun isCompared(id: String) = id in selectedIds
    fun toggleComparison(id: String) {
        if (id in selectedIds) selectedIds.remove(id)
        else if (selectedIds.size < 3) selectedIds.add(id)
        persist()
    }
    fun budgetText(): String = buildString {
        appendLine(string(R.string.budget_text_title))
        budgetProducts.forEach {
            appendLine(string(R.string.budget_text_line, quantity(it.id), it.name, currency(it.price * quantity(it.id))))
        }
        appendLine(string(R.string.budget_text_total, currency(budgetProducts.sumOf { it.price * quantity(it.id) })))
        append(string(R.string.budget_disclaimer))
    }

    private fun string(id: Int, vararg args: Any): String =
        getApplication<Application>().getString(id, *args)

    private fun persist() {
        val json = JSONObject()
        quantities.forEach { (id, quantity) -> json.put(id, quantity) }
        preferences.edit().putString("quantities", json.toString())
            .putStringSet("comparison", selectedIds.toSet()).apply()
    }

    private companion object {
        const val TAG = "Catalog"
    }
}

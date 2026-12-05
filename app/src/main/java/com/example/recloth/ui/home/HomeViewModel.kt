package com.example.recloth.ui.home

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.recloth.ReClothApp
import com.example.recloth.data.auth.AuthRepository
import com.example.recloth.data.auth.AuthUser
import com.example.recloth.data.catalog.Category
import com.example.recloth.data.catalog.Product
import com.example.recloth.data.catalog.ProductSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface ProductsState {
    data object Loading : ProductsState
    data class Loaded(val products: List<Product>) : ProductsState
    data object Error : ProductsState
}

data class HomeUiState(
    val category: Category,
    val products: ProductsState = ProductsState.Loading,
)

class HomeViewModel(
    private val savedState: SavedStateHandle,
    private val catalog: ProductSource,
    private val auth: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        HomeUiState(category = Category.fromName(savedState[KEY_CATEGORY]) ?: Category.Default)
    )
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()
    val user: StateFlow<AuthUser?> = auth.currentUser

    private var loadJob: Job? = null

    init {
        load(_uiState.value.category)
    }

    fun selectCategory(category: Category) {
        val current = _uiState.value
        if (category == current.category && current.products !is ProductsState.Error) return
        savedState[KEY_CATEGORY] = category.name
        load(category)
    }

    fun retry() = load(_uiState.value.category)

    fun signOut() = auth.signOut()

    private fun load(category: Category) {
        loadJob?.cancel()
        _uiState.update { it.copy(category = category, products = ProductsState.Loading) }
        loadJob = viewModelScope.launch {
            val products = try {
                ProductsState.Loaded(catalog.products(category))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ProductsState.Error
            }
            _uiState.update { it.copy(products = products) }
        }
    }

    companion object {
        internal const val KEY_CATEGORY = "category"

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as ReClothApp
                HomeViewModel(createSavedStateHandle(), app.container.catalog, app.container.auth)
            }
        }
    }
}

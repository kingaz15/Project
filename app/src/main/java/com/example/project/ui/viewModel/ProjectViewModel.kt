package com.example.project.ui.viewModel

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import com.example.project.data.LocalDataAppProvider
import com.example.project.model.Categories
import com.example.project.model.Products
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update


class ProjectViewModel: ViewModel() {

    private val _cartItems = mutableStateOf<List<Products>>(emptyList())
    private val _uiState = MutableStateFlow(
        ProjectUiState()
    )

    val uiState: StateFlow<ProjectUiState> = _uiState

    val cartItems: State<List<Products>>
        get() = _cartItems

    fun updateCurrentCategory(selectedCategories: Categories){
        _uiState.update {
            it.copy(currentCategory = selectedCategories)
        }
    }

    fun navigateToListCategory() {
        _uiState.update {
            it.copy(selected = true)
        }
    }

    fun navigateToDetailCategory() {
        _uiState.update {
            it.copy(selected = false)
        }
    }

    fun addToCart(products: Products) {
        _cartItems.value += products
    }
}

data class ProjectUiState(
    val categoriesList: List<Categories> = LocalDataAppProvider.getCategoriesData(),
    val currentCategory: Categories = LocalDataAppProvider.defaultCategory,
    val selected: Boolean = true
)
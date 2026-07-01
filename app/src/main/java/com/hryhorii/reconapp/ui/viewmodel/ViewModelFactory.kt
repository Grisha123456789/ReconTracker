package com.hryhorii.reconapp.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import com.hryhorii.reconapp.data.repository.ReconRepository

/** Tiny manual factory so every ViewModel can take the repository in its constructor. */
class ReconViewModelFactory(private val repository: ReconRepository) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T =
        when (modelClass) {
            CarListViewModel::class.java -> CarListViewModel(repository) as T
            AddCarViewModel::class.java -> AddCarViewModel(repository) as T
            CarDetailViewModel::class.java -> CarDetailViewModel(repository) as T
            else -> throw IllegalArgumentException("Unknown ViewModel class: $modelClass")
        }
}

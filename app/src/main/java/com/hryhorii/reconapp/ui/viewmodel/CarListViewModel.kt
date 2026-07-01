package com.hryhorii.reconapp.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hryhorii.reconapp.data.entity.Car
import com.hryhorii.reconapp.data.repository.ReconRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn

class CarListViewModel(private val repository: ReconRepository) : ViewModel() {

    enum class Filter { ALL, UNFINISHED }

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query

    private val _filter = MutableStateFlow(Filter.UNFINISHED)
    val filter: StateFlow<Filter> = _filter

    val cars: StateFlow<List<Car>> = combine(_query, _filter) { q, f -> q to f }
        .flatMapLatest { (q, f) ->
            when {
                q.isNotBlank() -> repository.searchCars(q)
                f == Filter.UNFINISHED -> repository.observeUnfinishedCars()
                else -> repository.observeCars()
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun onQueryChange(value: String) { _query.value = value }
    fun onFilterChange(value: Filter) { _filter.value = value }
}

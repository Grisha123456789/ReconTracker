package com.hryhorii.reconapp.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hryhorii.reconapp.data.entity.*
import com.hryhorii.reconapp.data.repository.ReconRepository
import com.hryhorii.reconapp.translate.TranslationHelper
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class CarDetailViewModel(
    private val repository: ReconRepository,
    private val translationHelper: TranslationHelper = TranslationHelper()
) : ViewModel() {

    private var carId: Long = 0

    fun init(carId: Long) {
        this.carId = carId
    }

    fun car(carId: Long): StateFlow<Car?> =
        repository.observeCar(carId).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun stages(carId: Long): StateFlow<List<Stage>> =
        repository.observeStages(carId).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun washItems(carId: Long): StateFlow<List<WashItem>> =
        repository.observeWashItems(carId).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun workersByRole(role: WorkerRole): StateFlow<List<Worker>> =
        repository.observeWorkersByRole(role).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Translation-assisted stage entry ---

    private val _draftPl = MutableStateFlow("")
    val draftPl: StateFlow<String> = _draftPl

    private val _translating = MutableStateFlow(false)
    val translating: StateFlow<Boolean> = _translating

    /** Called when user taps "Przetłumacz" after typing the RU/UK description. */
    fun requestTranslation(original: String) {
        if (original.isBlank()) return
        viewModelScope.launch {
            _translating.value = true
            val lang = translationHelper.identifyLanguage(original)
            _draftPl.value = translationHelper.translateToPolish(original, lang)
            _translating.value = false
        }
    }

    fun editDraftPl(value: String) { _draftPl.value = value }

    fun addStage(carId: Long, workerId: Long?, role: WorkerRole, original: String, cost: Double?) {
        viewModelScope.launch {
            repository.addStage(carId, workerId, role, original, _draftPl.value.ifBlank { original }, cost)
            _draftPl.value = ""
        }
    }

    fun addWorker(name: String, role: WorkerRole, onCreated: (Long) -> Unit) {
        viewModelScope.launch {
            val id = repository.addWorker(name, role)
            onCreated(id)
        }
    }

    fun addWashItem(carId: Long, name: String, price: Double?) {
        viewModelScope.launch { repository.addWashItem(carId, name, price) }
    }

    fun updateCar(car: Car) {
        viewModelScope.launch { repository.updateCar(car) }
    }

    fun changeStatus(car: Car, status: CarStatus) {
        viewModelScope.launch { repository.changeStatus(car, status) }
    }
}

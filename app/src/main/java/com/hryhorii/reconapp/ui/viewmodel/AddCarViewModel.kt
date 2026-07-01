package com.hryhorii.reconapp.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hryhorii.reconapp.data.entity.Car
import com.hryhorii.reconapp.data.entity.PhotoType
import com.hryhorii.reconapp.data.repository.ReconRepository
import com.hryhorii.reconapp.vin.VinLookupService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class AddCarUiState(
    val plateNumber: String = "",
    val vin: String = "",
    val make: String = "",
    val model: String = "",
    val year: String = "",
    val vinLookupInProgress: Boolean = false,
    val vinLookupSourceNote: String? = null, // shown to user: "auto (vindecoder.eu)" or "wpisz ręcznie"
    val pendingPhotos: Map<PhotoType, String> = emptyMap(), // type -> file path, EXTERIOR/INTERIOR can repeat via list in real impl
    val savedCarId: Long? = null
)

class AddCarViewModel(
    private val repository: ReconRepository,
    private val vinLookupService: VinLookupService = VinLookupService()
) : ViewModel() {

    private val _state = MutableStateFlow(AddCarUiState())
    val state: StateFlow<AddCarUiState> = _state

    fun onPlateChanged(value: String) { _state.value = _state.value.copy(plateNumber = value.uppercase()) }
    fun onVinChanged(value: String) { _state.value = _state.value.copy(vin = value.uppercase()) }
    fun onMakeChanged(value: String) { _state.value = _state.value.copy(make = value) }
    fun onModelChanged(value: String) { _state.value = _state.value.copy(model = value) }
    fun onYearChanged(value: String) { _state.value = _state.value.copy(year = value.filter { it.isDigit() }) }

    /** Called after the VIN field has a plausible 17-char value (from OCR or typed). */
    fun tryAutoLookup() {
        val vin = _state.value.vin
        if (vin.length != 17) return
        viewModelScope.launch {
            _state.value = _state.value.copy(vinLookupInProgress = true)
            val result = vinLookupService.lookup(vin)
            _state.value = if (result != null) {
                _state.value.copy(
                    make = result.make ?: _state.value.make,
                    model = result.model ?: _state.value.model,
                    year = result.year?.toString() ?: _state.value.year,
                    vinLookupInProgress = false,
                    vinLookupSourceNote = "Auto (${result.source}) — sprawdź poprawność"
                )
            } else {
                _state.value.copy(
                    vinLookupInProgress = false,
                    vinLookupSourceNote = "Nie udało się rozpoznać automatycznie — wpisz markę/model ręcznie"
                )
            }
        }
    }

    fun registerPhoto(type: PhotoType, filePath: String) {
        _state.value = _state.value.copy(pendingPhotos = _state.value.pendingPhotos + (type to filePath))
    }

    fun save() {
        val s = _state.value
        if (s.plateNumber.isBlank()) return
        viewModelScope.launch {
            val car = Car(
                plateNumber = s.plateNumber,
                vin = s.vin.ifBlank { null },
                make = s.make.ifBlank { null },
                model = s.model.ifBlank { null },
                year = s.year.toIntOrNull(),
                intakeDate = System.currentTimeMillis()
            )
            val carId = repository.addCar(car)
            s.pendingPhotos.forEach { (type, path) ->
                repository.addPhoto(carId, null, type, path)
            }
            _state.value = s.copy(savedCarId = carId)
        }
    }
}

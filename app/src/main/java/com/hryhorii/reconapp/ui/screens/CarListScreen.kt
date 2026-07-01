package com.hryhorii.reconapp.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.hryhorii.reconapp.data.entity.Car
import com.hryhorii.reconapp.ui.viewmodel.CarListViewModel
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CarListScreen(
    viewModel: CarListViewModel,
    onAddCar: () -> Unit,
    onOpenCar: (Long) -> Unit
) {
    val cars by viewModel.cars.collectAsState()
    val query by viewModel.query.collectAsState()
    val filter by viewModel.filter.collectAsState()

    Scaffold(
        topBar = { TopAppBar(title = { Text("Pojazdy / Машины") }) },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddCar) { Icon(Icons.Default.Add, contentDescription = "Dodaj pojazd") }
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).padding(12.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = viewModel::onQueryChange,
                label = { Text("Szukaj: nr rej., VIN, marka, model") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Row {
                FilterChip(
                    selected = filter == CarListViewModel.Filter.UNFINISHED,
                    onClick = { viewModel.onFilterChange(CarListViewModel.Filter.UNFINISHED) },
                    label = { Text("W trakcie") }
                )
                Spacer(Modifier.width(8.dp))
                FilterChip(
                    selected = filter == CarListViewModel.Filter.ALL,
                    onClick = { viewModel.onFilterChange(CarListViewModel.Filter.ALL) },
                    label = { Text("Wszystkie") }
                )
            }
            Spacer(Modifier.height(8.dp))
            LazyColumn {
                items(cars) { car -> CarRow(car = car, onClick = { onOpenCar(car.id) }) }
            }
        }
    }
}

@Composable
private fun CarRow(car: Car, onClick: () -> Unit) {
    val dateFmt = remember { SimpleDateFormat("dd.MM.yyyy", Locale("pl", "PL")) }
    ElevatedCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(
                text = listOfNotNull(car.make, car.model).joinToString(" ").ifBlank { "Pojazd bez marki" },
                style = MaterialTheme.typography.titleMedium
            )
            Text("Nr rej.: ${car.plateNumber}", style = MaterialTheme.typography.bodyMedium)
            Text("Status: ${car.status}", style = MaterialTheme.typography.bodySmall)
            Text("Przyjęto: ${dateFmt.format(car.intakeDate)}", style = MaterialTheme.typography.bodySmall)
        }
    }
}

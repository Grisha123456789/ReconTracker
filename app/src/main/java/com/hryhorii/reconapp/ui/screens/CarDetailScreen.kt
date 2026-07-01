package com.hryhorii.reconapp.ui.screens

import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.hryhorii.reconapp.data.entity.*
import com.hryhorii.reconapp.pdf.ReportPdfGenerator
import com.hryhorii.reconapp.ui.viewmodel.CarDetailViewModel
import java.text.SimpleDateFormat
import java.util.Locale

private val roleLabels = mapOf(
    WorkerRole.MECHANIC to "Mechanik",
    WorkerRole.ELECTRICIAN to "Elektryk",
    WorkerRole.BODYWORK to "Blacharz",
    WorkerRole.OTHER to "Inne"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CarDetailScreen(carId: Long, viewModel: CarDetailViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val car by viewModel.car(carId).collectAsState()
    val stages by viewModel.stages(carId).collectAsState()
    val washItems by viewModel.washItems(carId).collectAsState()

    var selectedRole by remember { mutableStateOf(WorkerRole.MECHANIC) }
    val dateFmt = remember { SimpleDateFormat("dd.MM.yyyy", Locale("pl", "PL")) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(listOfNotNull(car?.make, car?.model).joinToString(" ").ifBlank { "Pojazd" }) },
                navigationIcon = { TextButton(onClick = onBack) { Text("Wstecz") } }
            )
        }
    ) { padding ->
        val currentCar = car ?: run {
            Box(Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        Column(modifier = Modifier.padding(padding).padding(12.dp).verticalScroll(rememberScrollState())) {
            // --- Header / identity ---
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text("Nr rej.: ${currentCar.plateNumber}")
                    currentCar.vin?.let { Text("VIN: $it") }
                    Text("Status: ${currentCar.status}")
                    Text("Przyjęto: ${dateFmt.format(currentCar.intakeDate)}")
                    currentCar.lotDate?.let { Text("Na placu od: ${dateFmt.format(it)}") }
                }
            }

            Spacer(Modifier.height(12.dp))

            // --- Role tabs: who did what ---
            Text("Wykonane prace", style = MaterialTheme.typography.titleMedium)
            ScrollableTabRow(selectedTabIndex = WorkerRole.values().indexOf(selectedRole)) {
                WorkerRole.values().forEach { role ->
                    Tab(
                        selected = selectedRole == role,
                        onClick = { selectedRole = role },
                        text = { Text(roleLabels.getValue(role)) }
                    )
                }
            }

            StageEntrySection(carId = currentCar.id, role = selectedRole, viewModel = viewModel)

            Spacer(Modifier.height(8.dp))
            val roleStages = stages.filter { it.role == selectedRole }
            roleStages.forEach { stage ->
                Text("• ${dateFmt.format(stage.date)}: ${stage.descriptionPl}" + (stage.cost?.let { " (%.2f zł)".format(it) } ?: ""))
            }

            Spacer(Modifier.height(20.dp))
            HorizontalDivider()
            Spacer(Modifier.height(12.dp))

            // --- Wash checklist (flexible: items + reserved total field) ---
            WashSection(carId = currentCar.id, car = currentCar, washItems = washItems, viewModel = viewModel)

            Spacer(Modifier.height(20.dp))

            Button(onClick = {
                val generator = ReportPdfGenerator(context)
                val workerNames = emptyMap<Long, String>() // TODO: load names from repository for the PDF
                val file = generator.generate(currentCar, stages, washItems, workerNames)
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/pdf"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(intent, "Wyślij raport"))
            }) { Text("Generuj i wyślij PDF (dla szefa)") }
        }
    }
}

@Composable
private fun StageEntrySection(carId: Long, role: WorkerRole, viewModel: CarDetailViewModel) {
    val workers by viewModel.workersByRole(role).collectAsState()
    val draftPl by viewModel.draftPl.collectAsState()
    val translating by viewModel.translating.collectAsState()

    var selectedWorkerId by remember(role) { mutableStateOf<Long?>(null) }
    var newWorkerName by remember(role) { mutableStateOf("") }
    var description by remember(role) { mutableStateOf("") }
    var cost by remember(role) { mutableStateOf("") }
    var workerMenuExpanded by remember { mutableStateOf(false) }

    Column(Modifier.padding(top = 8.dp)) {
        Box {
            OutlinedButton(onClick = { workerMenuExpanded = true }) {
                Text(workers.firstOrNull { it.id == selectedWorkerId }?.name ?: "Wybierz osobę")
            }
            DropdownMenu(expanded = workerMenuExpanded, onDismissRequest = { workerMenuExpanded = false }) {
                workers.forEach { w ->
                    DropdownMenuItem(text = { Text(w.name) }, onClick = {
                        selectedWorkerId = w.id
                        workerMenuExpanded = false
                    })
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = newWorkerName,
                onValueChange = { newWorkerName = it },
                label = { Text("Dodaj nową osobę") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = {
                if (newWorkerName.isNotBlank()) {
                    viewModel.addWorker(newWorkerName, role) { id -> selectedWorkerId = id }
                    newWorkerName = ""
                }
            }) { Text("Dodaj") }
        }

        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { Text("Co zostało zrobione (po rosyjsku/ukraińsku)") },
            modifier = Modifier.fillMaxWidth()
        )
        Button(onClick = { viewModel.requestTranslation(description) }, enabled = description.isNotBlank()) {
            Text(if (translating) "Tłumaczenie..." else "Przetłumacz na polski")
        }
        if (draftPl.isNotBlank()) {
            OutlinedTextField(
                value = draftPl,
                onValueChange = viewModel::editDraftPl,
                label = { Text("Tekst po polsku (popraw jeśli trzeba)") },
                modifier = Modifier.fillMaxWidth()
            )
        }
        OutlinedTextField(
            value = cost,
            onValueChange = { cost = it.filter { c -> c.isDigit() || c == '.' } },
            label = { Text("Koszt (zł, opcjonalnie)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Button(
            onClick = {
                viewModel.addStage(carId, selectedWorkerId, role, description, cost.toDoubleOrNull())
                description = ""
                cost = ""
            },
            enabled = description.isNotBlank()
        ) { Text("Zapisz wpis") }
    }
}

@Composable
private fun WashSection(carId: Long, car: Car, washItems: List<WashItem>, viewModel: CarDetailViewModel) {
    var itemName by remember { mutableStateOf("") }
    var itemPrice by remember { mutableStateOf("") }

    Text("Mycie / detailing", style = MaterialTheme.typography.titleMedium)
    Text(
        "Lista usług jest otwarta — dodawaj pozycje w miarę ustalania cennika.",
        style = MaterialTheme.typography.bodySmall
    )
    LazyColumn(Modifier.heightIn(max = 240.dp)) {
        items(washItems) { item ->
            Text("• ${item.name}" + (item.price?.let { " — %.2f zł".format(it) } ?: ""))
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = itemName,
            onValueChange = { itemName = it },
            label = { Text("Usługa (np. Karcher, polerowanie)") },
            modifier = Modifier.weight(1f)
        )
        OutlinedTextField(
            value = itemPrice,
            onValueChange = { itemPrice = it.filter { c -> c.isDigit() || c == '.' } },
            label = { Text("Cena") },
            modifier = Modifier.width(100.dp)
        )
        TextButton(onClick = {
            if (itemName.isNotBlank()) {
                viewModel.addWashItem(carId, itemName, itemPrice.toDoubleOrNull())
                itemName = ""
                itemPrice = ""
            }
        }) { Text("Dodaj") }
    }
}

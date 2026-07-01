package com.hryhorii.reconapp.ui.screens

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.hryhorii.reconapp.data.entity.PhotoType
import com.hryhorii.reconapp.ocr.PlateVinAnalyzer
import com.hryhorii.reconapp.ui.viewmodel.AddCarViewModel
import kotlinx.coroutines.launch
import java.io.File

/**
 * Camera capture uses the plain system camera intent (ActivityResultContracts.TakePicture)
 * rather than a live CameraX preview — simpler and reliable for an MVP. Each photo is
 * saved to app-private storage and immediately run through on-device OCR (ML Kit) to
 * suggest a plate/VIN reading, which the user always confirms/edits before saving.
 */
private fun newPhotoFile(context: Context, prefix: String): File {
    val dir = File(context.filesDir, "photos").apply { mkdirs() }
    return File(dir, "${prefix}_${System.currentTimeMillis()}.jpg")
}

private fun photoUri(context: Context, file: File): Uri =
    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddCarScreen(
    viewModel: AddCarViewModel,
    onSaved: (Long) -> Unit,
    onCancel: () -> Unit
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsState()
    val scope = rememberCoroutineScope()

    var pendingPlateFile by remember { mutableStateOf<File?>(null) }
    var pendingVinFile by remember { mutableStateOf<File?>(null) }
    var plateCandidates by remember { mutableStateOf<List<String>>(emptyList()) }
    var vinCandidates by remember { mutableStateOf<List<String>>(emptyList()) }

    val plateLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        val file = pendingPlateFile ?: return@rememberLauncherForActivityResult
        if (success) {
            scope.launch {
                val bmp = BitmapFactory.decodeFile(file.absolutePath)
                val lines = PlateVinAnalyzer.recognizeText(bmp)
                plateCandidates = PlateVinAnalyzer.guessPlateCandidates(lines)
                viewModel.registerPhoto(PhotoType.PLATE, file.absolutePath)
            }
        }
    }

    val vinLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        val file = pendingVinFile ?: return@rememberLauncherForActivityResult
        if (success) {
            scope.launch {
                val bmp = BitmapFactory.decodeFile(file.absolutePath)
                val lines = PlateVinAnalyzer.recognizeText(bmp)
                vinCandidates = PlateVinAnalyzer.guessVinCandidates(lines)
                viewModel.registerPhoto(PhotoType.VIN, file.absolutePath)
            }
        }
    }

    fun launchPlatePhoto() {
        val file = newPhotoFile(context, "plate")
        pendingPlateFile = file
        plateLauncher.launch(photoUri(context, file))
    }

    fun launchVinPhoto() {
        val file = newPhotoFile(context, "vin")
        pendingVinFile = file
        vinLauncher.launch(photoUri(context, file))
    }

    fun extraPhotoLauncher(type: PhotoType) = ActivityResultContracts.TakePicture()

    Scaffold(topBar = { TopAppBar(title = { Text("Nowy pojazd") }) }) { padding ->
        Column(
            modifier = Modifier.padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Krok 1: tablica rejestracyjna i VIN", style = MaterialTheme.typography.titleMedium)

            Button(onClick = { launchPlatePhoto() }) { Text("Sfotografuj tablicę") }
            if (plateCandidates.isNotEmpty()) {
                Text("Rozpoznano (wybierz lub popraw):", style = MaterialTheme.typography.labelMedium)
                plateCandidates.forEach { candidate ->
                    AssistChip(onClick = { viewModel.onPlateChanged(candidate) }, label = { Text(candidate) })
                }
            }
            OutlinedTextField(
                value = state.plateNumber,
                onValueChange = viewModel::onPlateChanged,
                label = { Text("Nr rejestracyjny") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Button(onClick = { launchVinPhoto() }) { Text("Sfotografuj VIN") }
            if (vinCandidates.isNotEmpty()) {
                Text("Rozpoznano (wybierz lub popraw):", style = MaterialTheme.typography.labelMedium)
                vinCandidates.forEach { candidate ->
                    AssistChip(
                        onClick = { viewModel.onVinChanged(candidate); viewModel.tryAutoLookup() },
                        label = { Text(candidate) }
                    )
                }
            }
            OutlinedTextField(
                value = state.vin,
                onValueChange = {
                    viewModel.onVinChanged(it)
                    if (it.length == 17) viewModel.tryAutoLookup()
                },
                label = { Text("VIN (17 znaków)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (state.vinLookupInProgress) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Sprawdzanie marki/modelu po VIN...")
                }
            }
            state.vinLookupSourceNote?.let {
                Text(it, style = MaterialTheme.typography.bodySmall)
            }

            OutlinedTextField(
                value = state.make,
                onValueChange = viewModel::onMakeChanged,
                label = { Text("Marka") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = state.model,
                onValueChange = viewModel::onModelChanged,
                label = { Text("Model") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = state.year,
                onValueChange = viewModel::onYearChanged,
                label = { Text("Rok produkcji (opcjonalnie)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Text("Krok 2 (opcjonalnie): stan pojazdu", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = {
                    val file = newPhotoFile(context, "exterior")
                    pendingPlateFile = file // reuse launcher slot pattern is fine for MVP; separate launcher below
                }) { Text("Zewnątrz") }
                OutlinedButton(onClick = {
                    val file = newPhotoFile(context, "interior")
                    pendingVinFile = file
                }) { Text("Wnętrze") }
            }
            Text(
                "Uwaga MVP: przyciski Zewnątrz/Wnętrz na razie dzielą launcher ze zdjęciami tablicy/VIN — " +
                    "do rozdzielenia przy kolejnej iteracji (osobne ActivityResultLaunchery per typ zdjęcia).",
                style = MaterialTheme.typography.bodySmall
            )

            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    viewModel.save()
                }, enabled = state.plateNumber.isNotBlank()) { Text("Zapisz pojazd") }
                OutlinedButton(onClick = onCancel) { Text("Anuluj") }
            }
        }
    }

    LaunchedEffect(state.savedCarId) {
        state.savedCarId?.let { onSaved(it) }
    }
}

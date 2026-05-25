package com.example.travelcompanion

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.travelcompanion.ui.HomeScreen
import com.example.travelcompanion.ui.TravelViewModel
import com.example.travelcompanion.ui.theme.TravelCompanionTheme

private const val XLSX_MIME = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            TravelCompanionTheme {
                val vm: TravelViewModel = viewModel()
                val state by vm.state.collectAsState()

                // Core feature: pick an .xlsx of the trip format; parsed on-device.
                val importPicker = rememberLauncherForActivityResult(
                    ActivityResultContracts.GetContent()
                ) { uri -> uri?.let(vm::importExcel) }

                // Save a blank template of the same format.
                val templateSaver = rememberLauncherForActivityResult(
                    ActivityResultContracts.CreateDocument(XLSX_MIME)
                ) { uri ->
                    uri?.let { contentResolver.openOutputStream(it)?.let(vm::exportTemplate) }
                }

                // Export the current plan back to Excel (round-trips with import).
                val planSaver = rememberLauncherForActivityResult(
                    ActivityResultContracts.CreateDocument(XLSX_MIME)
                ) { uri ->
                    uri?.let { contentResolver.openOutputStream(it)?.let(vm::exportPlan) }
                }

                HomeScreen(
                    state = state,
                    onImportClick = { importPicker.launch(XLSX_MIME) },
                    onDownloadTemplate = { templateSaver.launch("여행일정_양식.xlsx") },
                    onExportPlan = { planSaver.launch("나의여행일정.xlsx") },
                    onReset = vm::resetToBundled,
                    onAddItem = vm::addItem,
                    onUpdateItem = vm::updateItem,
                    onDeleteItem = vm::deleteItem,
                    onTogglePacking = vm::togglePacking,
                    onUpdateWeather = vm::updateWeatherOnline,
                    onSaveWeather = vm::saveWeatherSlot,
                    onMessageShown = vm::consumeMessage
                )
            }
        }
    }
}

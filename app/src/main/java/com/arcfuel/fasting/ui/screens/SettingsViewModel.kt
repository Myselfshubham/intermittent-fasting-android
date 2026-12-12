package com.arcfuel.fasting.ui.screens

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.arcfuel.fasting.ArcFuelApplication
import com.arcfuel.fasting.data.BackupCodec
import com.arcfuel.fasting.update.UpdateInfo
import com.arcfuel.fasting.update.UpdateService
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data class UpToDate(val versionName: String) : UpdateState
    data class Available(val info: UpdateInfo) : UpdateState
    data class Downloading(val info: UpdateInfo, val progress: Float) : UpdateState
    data class ReadyToInstall(val info: UpdateInfo, val apk: File) : UpdateState
    data class Failed(val message: String) : UpdateState
}

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = (application as ArcFuelApplication).repository

    val installedVersionName: String = UpdateService.installedVersionName(application)
    private val installedVersionCode: Long = UpdateService.installedVersionCode(application)

    private val _updateState = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val updateState: StateFlow<UpdateState> = _updateState.asStateFlow()

    private val _dataMessage = MutableStateFlow<String?>(null)
    val dataMessage: StateFlow<String?> = _dataMessage.asStateFlow()

    fun exportBackup(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            _dataMessage.value = runCatching {
                val backup = repository.exportBackup(System.currentTimeMillis())
                val json = BackupCodec.encode(backup)
                val stream = getApplication<Application>().contentResolver.openOutputStream(uri, "wt")
                    ?: error("The file could not be opened for writing.")
                stream.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                "Backup saved. ${backup.foods.size} foods, ${backup.diary.size} diary entries, ${backup.fasts.size} fasts."
            }.getOrElse { "Export failed: ${it.message ?: "unknown error"}" }
        }
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            _dataMessage.value = runCatching {
                val text = getApplication<Application>().contentResolver.openInputStream(uri)
                    ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                    ?: error("The file could not be opened.")
                val summary = repository.importBackup(BackupCodec.decode(text))
                if (summary.total == 0) {
                    "Nothing new to import. Everything in the file is already here."
                } else {
                    "Imported ${summary.foods} foods, ${summary.diary} diary entries and ${summary.fasts} fasts."
                }
            }.getOrElse { "Import failed: ${it.message ?: "this is not a valid Arc Fuel backup"}" }
        }
    }

    fun checkForUpdates() {
        if (_updateState.value is UpdateState.Checking) return
        _updateState.value = UpdateState.Checking
        viewModelScope.launch {
            _updateState.value = runCatching { UpdateService.fetchLatest() }
                .map { latest ->
                    if (latest.isNewerThan(installedVersionCode)) UpdateState.Available(latest)
                    else UpdateState.UpToDate(installedVersionName)
                }
                .getOrElse { UpdateState.Failed("Could not check for updates. ${it.message ?: ""}".trim()) }
        }
    }

    fun downloadUpdate() {
        val info = (_updateState.value as? UpdateState.Available)?.info ?: return
        _updateState.value = UpdateState.Downloading(info, 0f)
        viewModelScope.launch {
            _updateState.value = runCatching {
                UpdateService.download(getApplication(), info) { progress ->
                    _updateState.value = UpdateState.Downloading(info, progress)
                }
            }.map { apk -> UpdateState.ReadyToInstall(info, apk) }
                .getOrElse { UpdateState.Failed("Download failed. ${it.message ?: ""}".trim()) }
        }
    }

    /** Returns false when the user first has to allow installs from this app; the settings page is opened for them. */
    fun installUpdate(): Boolean {
        val ready = _updateState.value as? UpdateState.ReadyToInstall ?: return false
        val app = getApplication<Application>()
        if (!UpdateService.canInstallPackages(app)) {
            UpdateService.openUnknownSourcesSettings(app)
            return false
        }
        UpdateService.install(app, ready.apk)
        return true
    }
}

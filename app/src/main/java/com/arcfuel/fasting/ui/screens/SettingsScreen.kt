package com.arcfuel.fasting.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.arcfuel.fasting.ui.components.HudBackground
import com.arcfuel.fasting.ui.components.GradientButton
import com.arcfuel.fasting.ui.components.HudCard
import com.arcfuel.fasting.ui.components.HudSectionTitle
import com.arcfuel.fasting.ui.theme.ArcCyan
import com.arcfuel.fasting.ui.theme.CaptainBlue
import com.arcfuel.fasting.ui.theme.HulkGreen
import com.arcfuel.fasting.ui.theme.IronRed
import com.arcfuel.fasting.ui.theme.SpaceBlack
import com.arcfuel.fasting.ui.theme.SpaceSurfaceHigh
import com.arcfuel.fasting.ui.theme.TextMuted
import com.arcfuel.fasting.ui.theme.TextPrimary
import com.arcfuel.fasting.ui.theme.VibraniumGold
import java.time.LocalDate
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(onBack: () -> Unit, viewModel: SettingsViewModel = viewModel()) {
    BackHandler(onBack = onBack)

    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    val dataMessage by viewModel.dataMessage.collectAsStateWithLifecycle()

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri -> uri?.let(viewModel::exportBackup) }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(viewModel::importBackup)
    }

    Box(modifier = Modifier.fillMaxSize().background(SpaceBlack)) {
        HudBackground(modifier = Modifier.fillMaxSize())

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = ArcCyan)
                }
                Text("SETTINGS", style = MaterialTheme.typography.headlineMedium, color = ArcCyan)
            }

            HudCard(accent = ArcCyan) {
                HudSectionTitle("DATA VAULT")
                Spacer(Modifier.height(8.dp))
                Text(
                    "Save your foods, diary and fasts to one file, or restore them from a backup. " +
                        "Importing the same file twice never creates duplicates.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted,
                )
                Spacer(Modifier.height(14.dp))
                GradientButton(
                    text = "EXPORT BACKUP",
                    onClick = { exportLauncher.launch("arcfuel-backup-${LocalDate.now()}.json") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = listOf(ArcCyan, CaptainBlue),
                )
                Spacer(Modifier.height(10.dp))
                GradientButton(
                    text = "IMPORT BACKUP",
                    onClick = {
                        importLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream"))
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = listOf(VibraniumGold, IronRed),
                )
                AnimatedVisibility(visible = dataMessage != null, enter = fadeIn(tween(300)), exit = fadeOut()) {
                    Text(
                        text = dataMessage.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary,
                        modifier = Modifier.padding(top = 12.dp),
                    )
                }
            }

            HudCard(accent = HulkGreen) {
                HudSectionTitle("UPDATES", color = HulkGreen)
                Spacer(Modifier.height(8.dp))
                Text(
                    "Installed version ${viewModel.installedVersionName}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary,
                )
                Spacer(Modifier.height(8.dp))
                AnimatedContent(targetState = updateState, label = "updateStatus") { state ->
                    when (state) {
                        UpdateState.Idle -> UpdateText("Check GitHub for a newer build of Arc Fuel.")
                        UpdateState.Checking -> UpdateText("Scanning the armory for a new build...")
                        is UpdateState.UpToDate -> UpdateText("You are on the latest build (${state.versionName}).")
                        is UpdateState.Available -> UpdateText("Version ${state.info.versionName} is ready to download.")
                        is UpdateState.Downloading -> Column {
                            LinearProgressIndicator(
                                progress = { state.progress },
                                modifier = Modifier.fillMaxWidth(),
                                color = HulkGreen,
                                trackColor = SpaceSurfaceHigh,
                            )
                            Spacer(Modifier.height(6.dp))
                            UpdateText("Downloading ${(state.progress * 100).roundToInt()}%")
                        }
                        is UpdateState.ReadyToInstall -> UpdateText(
                            "Download complete. If Android asks, allow installs from Arc Fuel, then tap install again.",
                        )
                        is UpdateState.Failed -> Text(
                            state.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = IronRed,
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                when (updateState) {
                    is UpdateState.Available -> GradientButton(
                        text = "DOWNLOAD UPDATE",
                        onClick = viewModel::downloadUpdate,
                        modifier = Modifier.fillMaxWidth(),
                        colors = listOf(HulkGreen, ArcCyan),
                    )
                    is UpdateState.ReadyToInstall -> GradientButton(
                        text = "INSTALL NOW",
                        onClick = { viewModel.installUpdate() },
                        modifier = Modifier.fillMaxWidth(),
                        colors = listOf(HulkGreen, ArcCyan),
                    )
                    is UpdateState.Downloading -> Unit
                    else -> GradientButton(
                        text = "CHECK FOR UPDATES",
                        onClick = viewModel::checkForUpdates,
                        modifier = Modifier.fillMaxWidth(),
                        colors = listOf(HulkGreen, ArcCyan),
                        enabled = updateState !is UpdateState.Checking,
                    )
                }
            }

            HudCard(accent = VibraniumGold) {
                HudSectionTitle("ABOUT", color = VibraniumGold)
                Spacer(Modifier.height(8.dp))
                Text(
                    "Arc Fuel is an independent fan project inspired by the Avengers. It is not made by, " +
                        "affiliated with, or endorsed by Marvel Entertainment. The shield, colours and " +
                        "animations are original artwork. The fonts are licensed under the SIL Open Font License.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted,
                )
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun UpdateText(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = TextMuted)
}

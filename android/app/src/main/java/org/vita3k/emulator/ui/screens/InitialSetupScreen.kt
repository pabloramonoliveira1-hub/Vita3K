package org.vita3k.emulator.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.vita3k.emulator.data.FirmwareInstallState

@Composable
fun InitialSetupScreen(
    firmwareInstallState: FirmwareInstallState = FirmwareInstallState(),
    preferredLanguageIndex: Int = 0,
    dismissLabel: String = "Pular",
    onInstallFirmware: () -> Unit = {},
    onDownloadMainFirmware: () -> Unit = {},
    onDownloadFontPackage: () -> Unit = {},
    onSelectLanguage: (Int) -> Unit = {},
    onSkip: () -> Unit = {},
    onFinish: () -> Unit = {}
) {
    val languages = listOf(
        "Português (Brasil)",
        "English (United States)",
        "Español (España)",
        "日本語"
    )
    var selectedIndex by remember(preferredLanguageIndex) {
        mutableIntStateOf(preferredLanguageIndex.coerceIn(0, languages.lastIndex))
    }
    var languageMenuExpanded by remember { mutableStateOf(false) }

    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Configuração Inicial do CetusX",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = onSkip) {
                    Text(dismissLabel)
                }
            }

            Text(
                text = "Selecione o idioma do sistema e instale o firmware oficial do PS Vita para começar a jogar.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Card(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Language, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Idioma do Sistema",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Box {
                        OutlinedButton(
                            onClick = { languageMenuExpanded = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(languages[selectedIndex])
                        }

                        DropdownMenu(
                            expanded = languageMenuExpanded,
                            onDismissRequest = { languageMenuExpanded = false }
                        ) {
                            languages.forEachIndexed { idx, lang ->
                                DropdownMenuItem(
                                    text = { Text(lang) },
                                    onClick = {
                                        selectedIndex = idx
                                        languageMenuExpanded = false
                                        onSelectLanguage(idx)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Firmware & Font Package",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (firmwareInstallState.mainFirmwareInstalled || firmwareInstallState.fontPackageInstalled) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Instalado",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Button(
                        onClick = onDownloadMainFirmware,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Baixar Firmware PS Vita")
                    }

                    Button(
                        onClick = onDownloadFontPackage,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Baixar Font Package")
                    }

                    OutlinedButton(
                        onClick = onInstallFirmware,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Instalar Arquivo de Firmware (.PUP)")
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            Button(
                onClick = onFinish,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(
                    text = "Concluir Configuração",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

package com.example.kalkulator.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kalkulator.domain.MagicTriggerMode
import com.example.kalkulator.sensor.SensorDebugInfo
import com.example.kalkulator.ui.theme.CalculatorColors
import com.example.kalkulator.ui.theme.SfProDisplay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomTextEditorScreen(
    initialText: String,
    magicEnabled: Boolean,
    oneShotAntiCopy: Boolean,
    wordByWordReveal: Boolean,
    selectedMode: MagicTriggerMode,
    hasCoverSensor: Boolean,
    sensorDebug: SensorDebugInfo,
    onToggleMagic: () -> Unit,
    onToggleOneShotAntiCopy: () -> Unit,
    onToggleWordByWordReveal: () -> Unit,
    onSelectMode: (MagicTriggerMode) -> Unit,
    onSave: (String) -> Unit,
    onBack: () -> Unit,
) {
    var draft by rememberSaveable(initialText) { mutableStateOf(initialText) }

    BackHandler(onBack = onBack)

    Scaffold(
        containerColor = CalculatorColors.Background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Pengaturan Sulap",
                        color = CalculatorColors.PrimaryText,
                        fontFamily = SfProDisplay,
                        fontWeight = FontWeight.Medium,
                        fontSize = 18.sp,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali",
                            tint = CalculatorColors.OperatorButton,
                        )
                    }
                },
                actions = {
                    TextButton(onClick = { onSave(draft.trim()) }) {
                        Text(
                            text = "OK",
                            color = CalculatorColors.OperatorButton,
                            fontFamily = SfProDisplay,
                            fontWeight = FontWeight.Medium,
                            fontSize = 17.sp,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = CalculatorColors.Background,
                ),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(CalculatorColors.Background)
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                label = {
                    Text(
                        text = "Pesan Ajaib",
                        fontFamily = SfProDisplay,
                    )
                },
                placeholder = {
                    Text(
                        text = "Masukkan custom text",
                        color = CalculatorColors.SecondaryText,
                        fontFamily = SfProDisplay,
                    )
                },
                textStyle = TextStyle(
                    color = CalculatorColors.PrimaryText,
                    fontSize = 22.sp,
                    fontFamily = SfProDisplay,
                ),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = CalculatorColors.CardSurface,
                    unfocusedContainerColor = CalculatorColors.CardSurface,
                    focusedBorderColor = CalculatorColors.OperatorButton,
                    unfocusedBorderColor = CalculatorColors.CardSurface,
                    focusedLabelColor = CalculatorColors.OperatorButton,
                    unfocusedLabelColor = CalculatorColors.SecondaryText,
                    cursorColor = CalculatorColors.OperatorButton,
                ),
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(20.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(CalculatorColors.CardSurface),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = "Aktifkan Sulap",
                            color = CalculatorColors.PrimaryText,
                            fontSize = 17.sp,
                            fontFamily = SfProDisplay,
                            fontWeight = FontWeight.Medium,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Aktifkan sensor pemicu pesan ajaib",
                            color = CalculatorColors.SecondaryText,
                            fontSize = 13.sp,
                            fontFamily = SfProDisplay,
                        )
                    }

                    Switch(
                        checked = magicEnabled,
                        onCheckedChange = { onToggleMagic() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = CalculatorColors.PrimaryText,
                            checkedTrackColor = CalculatorColors.OperatorButton,
                        ),
                    )
                }

                HorizontalDivider(
                    color = CalculatorColors.Background,
                    thickness = 0.75.dp,
                    modifier = Modifier.padding(start = 16.dp),
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = "Anti-Tiru (Sekali Pakai)",
                            color = CalculatorColors.PrimaryText,
                            fontSize = 17.sp,
                            fontFamily = SfProDisplay,
                            fontWeight = FontWeight.Medium,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Otomatis terkunci setelah sulap selesai agar tidak bisa ditiru teman. Tekan tombol AC 3x berturut-turut untuk mengaktifkan 1x lagi.",
                            color = CalculatorColors.SecondaryText,
                            fontSize = 13.sp,
                            fontFamily = SfProDisplay,
                        )
                    }

                    Switch(
                        checked = oneShotAntiCopy,
                        onCheckedChange = { onToggleOneShotAntiCopy() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = CalculatorColors.PrimaryText,
                            checkedTrackColor = CalculatorColors.OperatorButton,
                        ),
                    )
                }

                HorizontalDivider(
                    color = CalculatorColors.Background,
                    thickness = 0.75.dp,
                    modifier = Modifier.padding(start = 16.dp),
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = "Muncul Per Kata",
                            color = CalculatorColors.PrimaryText,
                            fontSize = 17.sp,
                            fontFamily = SfProDisplay,
                            fontWeight = FontWeight.Medium,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Pemicu ke-1 munculkan kata pertama, pemicu berikutnya lanjut kata selanjutnya",
                            color = CalculatorColors.SecondaryText,
                            fontSize = 13.sp,
                            fontFamily = SfProDisplay,
                        )
                    }

                    Switch(
                        checked = wordByWordReveal,
                        onCheckedChange = { onToggleWordByWordReveal() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = CalculatorColors.PrimaryText,
                            checkedTrackColor = CalculatorColors.OperatorButton,
                        ),
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Text(
                text = "MODE PEMICU",
                color = CalculatorColors.SecondaryText,
                fontSize = 12.sp,
                fontFamily = SfProDisplay,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(start = 12.dp, bottom = 8.dp),
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(CalculatorColors.CardSurface),
            ) {
                MagicTriggerMode.entries.forEachIndexed { index, mode ->
                    val supported = !mode.usesProximity || hasCoverSensor
                    val isSelected = mode == selectedMode

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .alpha(if (supported) 1f else 0.45f)
                            .clickable(enabled = supported) { onSelectMode(mode) }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = mode.title,
                                color = CalculatorColors.PrimaryText,
                                fontSize = 16.sp,
                                fontFamily = SfProDisplay,
                                fontWeight = FontWeight.Medium,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (supported) {
                                    mode.subtitle
                                } else {
                                    "Sensor proximity tidak tersedia di perangkat ini"
                                },
                                color = CalculatorColors.SecondaryText,
                                fontSize = 13.sp,
                                fontFamily = SfProDisplay,
                            )
                        }

                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Dipilih",
                                tint = CalculatorColors.OperatorButton,
                            )
                        }
                    }

                    if (index < MagicTriggerMode.entries.lastIndex) {
                        HorizontalDivider(
                            color = CalculatorColors.Background,
                            thickness = 0.75.dp,
                            modifier = Modifier.padding(start = 16.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "TES SENSOR (COBA TUTUP BAGIAN ATAS LAYAR)",
                color = CalculatorColors.SecondaryText,
                fontSize = 12.sp,
                fontFamily = SfProDisplay,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(start = 12.dp, bottom = 8.dp),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(CalculatorColors.CardSurface)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    val proxText = if (sensorDebug.hasProximity) {
                        if (sensorDebug.isProximityNear) "Proximity: Dekat" else "Proximity: Jauh"
                    } else {
                        "Proximity: Tidak ada"
                    }
                    val lightText = sensorDebug.lightLux?.let { "Cahaya: ${it.toInt()} lux" }
                        ?: "Cahaya: -"
                    Text(
                        text = "$proxText  •  $lightText",
                        color = CalculatorColors.PrimaryText,
                        fontSize = 14.sp,
                        fontFamily = SfProDisplay,
                    )
                }

                Text(
                    text = if (sensorDebug.isCovered) "TERTUTUP" else "TERBUKA",
                    color = if (sensorDebug.isCovered) {
                        CalculatorColors.OperatorButton
                    } else {
                        CalculatorColors.SecondaryText
                    },
                    fontSize = 13.sp,
                    fontFamily = SfProDisplay,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }
}

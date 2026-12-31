package com.example.kalkulator.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kalkulator.ui.theme.CalculatorColors
import com.example.kalkulator.ui.theme.SfProDisplay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomTextEditorScreen(
    initialText: String,
    shakeEnabled: Boolean,
    onToggleShake: () -> Unit,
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
                        text = "Custom Text",
                        color = CalculatorColors.PrimaryText,
                        fontFamily = SfProDisplay,
                        fontWeight = FontWeight.SemiBold,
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
                            fontWeight = FontWeight.SemiBold,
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

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(CalculatorColors.CardSurface)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = "Fitur Shake",
                        color = CalculatorColors.PrimaryText,
                        fontSize = 17.sp,
                        fontFamily = SfProDisplay,
                        fontWeight = FontWeight.Medium,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Goyangkan HP saat layar tidak 0 (tahan tombol 0 untuk toggle cepat)",
                        color = CalculatorColors.SecondaryText,
                        fontSize = 13.sp,
                        fontFamily = SfProDisplay,
                    )
                }

                Switch(
                    checked = shakeEnabled,
                    onCheckedChange = { onToggleShake() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = CalculatorColors.PrimaryText,
                        checkedTrackColor = CalculatorColors.OperatorButton,
                    ),
                )
            }
        }
    }
}

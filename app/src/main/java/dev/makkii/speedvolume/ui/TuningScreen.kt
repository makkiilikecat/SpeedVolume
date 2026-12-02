package dev.makkii.speedvolume.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.makkii.speedvolume.data.GainPreset
import dev.makkii.speedvolume.ui.components.ToggleRow
import dev.makkii.speedvolume.data.ResponseSpeed
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TuningScreen(
    uiState: MainUiState,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier,
) {
    val s = uiState.settings

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "presets") {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("ゲイン方式プリセット", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "音割れを防ぎたい場合は「減衰ベース」がおすすめです",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        GainPreset.entries.forEach { preset ->
                            val selected = abs(s.minGainDb - preset.minGainDb) < 0.2f &&
                                abs(s.maxGainDb - preset.maxGainDb) < 0.2f
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.applyPreset(preset) },
                                label = { Text(preset.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                ),
                            )
                        }
                    }
                }
            }
        }

        item(key = "gain_range") {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("ゲイン範囲 (dB)", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(12.dp))

                    SliderRow(
                        label = "停車時・低速時のゲイン",
                        valueText = String.format(Locale.US, "%+.1f dB", s.minGainDb),
                        value = s.minGainDb,
                        range = -18f..0f,
                        onValueChange = { viewModel.setMinGainDb((it * 2f).roundToInt() / 2f) },
                    )
                    Spacer(Modifier.height(8.dp))
                    SliderRow(
                        label = "高速時の最大ゲイン (安全上限 +3.0 dB)",
                        valueText = String.format(Locale.US, "%+.1f dB", s.maxGainDb),
                        value = s.maxGainDb,
                        range = -6f..3f,
                        onValueChange = { viewModel.setMaxGainDb((it * 2f).roundToInt() / 2f) },
                    )
                }
            }
        }

        item(key = "speed_range") {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("速度レンジ (km/h)", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(12.dp))

                    SliderRow(
                        label = "変化を開始する速度",
                        valueText = String.format(Locale.US, "%.0f km/h", s.minSpeedKmh),
                        value = s.minSpeedKmh,
                        range = 0f..60f,
                        onValueChange = { viewModel.setMinSpeed((it / 5f).roundToInt() * 5f) },
                    )
                    Spacer(Modifier.height(8.dp))
                    SliderRow(
                        label = "最大ゲインに達する速度",
                        valueText = String.format(Locale.US, "%.0f km/h", s.maxSpeedKmh),
                        value = s.maxSpeedKmh,
                        range = 40f..140f,
                        onValueChange = { viewModel.setMaxSpeed((it / 5f).roundToInt() * 5f) },
                    )
                }
            }
        }

        item(key = "behavior") {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("応答性と補完", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ResponseSpeed.entries.forEach { speed ->
                            FilterChip(
                                selected = s.responseSpeed == speed,
                                onClick = { viewModel.setResponseSpeed(speed) },
                                label = { Text(speed.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                ),
                            )
                        }
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 14.dp),
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )

                    ToggleRow(
                        title = "トンネル内・加速度振動補完",
                        subtitle = "GPS 喪失時に走行振動から速度を維持し、停車時は自動減衰",
                        checked = s.tunnelBridgeEnabled,
                        onCheckedChange = viewModel::setTunnelBridgeEnabled,
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 12.dp),
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )

                    ToggleRow(
                        title = "音割れ防止リミッター (-1.0 dBFS)",
                        subtitle = "ブースト使用時のクリッピングや突発的な大音量を防止",
                        checked = s.limiterEnabled,
                        onCheckedChange = viewModel::setLimiterEnabled,
                    )
                }
            }
        }
    }
}

@Composable
private fun SliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
        )
    }
}


package dev.makkii.speedvolume.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.makkii.speedvolume.data.SpeedVolumeSettings
import java.util.Locale

@Composable
fun MonitorScreen(
    uiState: MainUiState,
    onToggleMaster: (Boolean) -> Unit,
    onSimSpeedChange: (Float?) -> Unit,
    onSweepTest: () -> Unit,
    onRequestLocation: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val telemetry = uiState.telemetry
    val settings = uiState.settings
    val route = uiState.route
    val isActive = settings.enabled || uiState.simulatedSpeedKmh != null

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "hero") {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isActive) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                ),
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isActive) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Speed,
                                contentDescription = null,
                                tint = if (isActive) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (settings.enabled) "速度連動ボリューム ON" else "速度連動ボリューム OFF",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isActive) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = when {
                                    telemetry.guardedBypass -> "スピーカー検出のため 0 dB ガード中"
                                    telemetry.sweepRunning -> "スイープテスト実行中"
                                    isActive -> telemetry.speedReading.statusText
                                    else -> "スイッチをオンにすると自動追従します"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isActive) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = settings.enabled,
                            onCheckedChange = onToggleMaster,
                        )
                    }

                    Spacer(Modifier.height(18.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        MetricTile(
                            label = "推定速度",
                            value = String.format(Locale.US, "%.0f", telemetry.speedReading.estimatedSpeedKmh),
                            unit = "km/h",
                            modifier = Modifier.weight(1f),
                        )
                        MetricTile(
                            label = "適用ゲイン",
                            value = String.format(Locale.US, "%+.1f", telemetry.appliedGainDb),
                            unit = "dB",
                            modifier = Modifier.weight(1f),
                        )
                    }

                    if (settings.enabled && !uiState.checks.locationGranted) {
                        Spacer(Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = onRequestLocation,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("位置情報権限を許可して GPS を有効化")
                        }
                    }
                }
            }
        }

        item(key = "curve") {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "速度 → ゲインカーブ",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = String.format(
                                Locale.US,
                                "%+.1f〜%+.1f dB",
                                settings.minGainDb,
                                settings.maxGainDb,
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    GainCurveCanvas(
                        settings = settings,
                        currentSpeedKmh = telemetry.speedReading.estimatedSpeedKmh,
                        currentGainDb = telemetry.appliedGainDb,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "0 km/h",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = String.format(
                                Locale.US,
                                "開始 %.0f / 上限 %.0f km/h",
                                settings.minSpeedKmh,
                                settings.maxSpeedKmh,
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "120 km/h",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        item(key = "route_engine") {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = when {
                                route.routeLabel.contains("Bluetooth") -> Icons.Rounded.BluetoothAudio
                                route.isHeadphoneConnected -> Icons.Rounded.Headphones
                                else -> Icons.Rounded.Speaker
                            },
                            contentDescription = null,
                            tint = if (route.isHeadphoneConnected) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.tertiary
                            },
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = route.deviceName?.takeIf { it.isNotBlank() } ?: route.routeLabel,
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = "${route.routeLabel} ・ メディア音量 ${route.mediaVolume}/${route.mediaMaxVolume}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        StatusBadge(
                            text = if (route.isHeadphoneConnected) "安全経路" else "ガード対象",
                            positive = route.isHeadphoneConnected,
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "DynamicsProcessing (Global)",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = when {
                                    !telemetry.serviceRunning -> "待機中（ON で自動アタッチ）"
                                    telemetry.engineStatus.enabled && telemetry.engineStatus.hasControl ->
                                        "有効・制御権あり (Limiter ${if (settings.limiterEnabled) "ON" else "OFF"})"
                                    telemetry.engineStatus.errorMessage != null ->
                                        "エラー: ${telemetry.engineStatus.errorMessage}"
                                    else -> "アタッチ済み"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        item(key = "simulation") {
            val simActive = uiState.simulatedSpeedKmh != null
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Science,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "机上テスト・シミュレーション",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = "移動せずに速度変化の滑らかさを確認できます",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = simActive,
                            onCheckedChange = { checked ->
                                onSimSpeedChange(if (checked) 0f else null)
                            },
                        )
                    }

                    if (simActive) {
                        val simVal = uiState.simulatedSpeedKmh ?: 0f
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = String.format(Locale.US, "仮想速度: %.0f km/h", simVal),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Slider(
                            value = simVal,
                            onValueChange = { onSimSpeedChange(it) },
                            valueRange = 0f..120f,
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = onSweepTest,
                        enabled = route.isHeadphoneConnected || !settings.headphoneOnlyGuard,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("滑らか減衰スイープ (0 → -8 dB → 0)")
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    unit: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = unit,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 6.dp),
                )
            }
        }
    }
}

@Composable
private fun StatusBadge(text: String, positive: Boolean) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (positive) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.tertiaryContainer
        },
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = if (positive) {
                MaterialTheme.colorScheme.onSecondaryContainer
            } else {
                MaterialTheme.colorScheme.onTertiaryContainer
            },
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun GainCurveCanvas(
    settings: SpeedVolumeSettings,
    currentSpeedKmh: Float,
    currentGainDb: Float,
    modifier: Modifier = Modifier,
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val lineColor = MaterialTheme.colorScheme.primary
    val dotColor = MaterialTheme.colorScheme.secondary
    val zeroColor = MaterialTheme.colorScheme.outline

    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .padding(12.dp),
    ) {
        val w = size.width
        val h = size.height
        val maxX = 120f
        val minY = -18f
        val maxY = 4f

        fun xOf(kmh: Float) = (kmh.coerceIn(0f, maxX) / maxX) * w
        fun yOf(db: Float) = h - ((db.coerceIn(minY, maxY) - minY) / (maxY - minY)) * h

        // グリッド線 (-12, -6, 0 dB)
        listOf(-12f, -6f, 0f).forEach { db ->
            val y = yOf(db)
            drawLine(
                color = if (db == 0f) zeroColor else gridColor,
                start = Offset(0f, y),
                end = Offset(w, y),
                strokeWidth = if (db == 0f) 2.5f else 1.5f,
            )
        }

        // カーブ本体
        val path = Path().apply {
            moveTo(xOf(0f), yOf(settings.computeTargetGainDb(0f)))
            lineTo(xOf(settings.minSpeedKmh), yOf(settings.minGainDb))
            lineTo(xOf(settings.maxSpeedKmh), yOf(settings.maxGainDb))
            lineTo(xOf(maxX), yOf(settings.maxGainDb))
        }
        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(width = 6f, cap = StrokeCap.Round),
        )

        // 現在位置ドット
        val cx = xOf(currentSpeedKmh)
        val cy = yOf(currentGainDb)
        drawCircle(color = dotColor.copy(alpha = 0.25f), radius = 16f, center = Offset(cx, cy))
        drawCircle(color = dotColor, radius = 8f, center = Offset(cx, cy))
    }
}

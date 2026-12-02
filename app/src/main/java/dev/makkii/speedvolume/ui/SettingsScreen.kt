package dev.makkii.speedvolume.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import dev.makkii.speedvolume.ui.components.ToggleRow

@Composable
fun SettingsScreen(
    uiState: MainUiState,
    viewModel: MainViewModel,
    onRequestLocation: () -> Unit,
    onRequestNotification: () -> Unit,
    onRequestBatteryOptimization: () -> Unit,
    onOpenAutostartSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val s = uiState.settings
    val checks = uiState.checks

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "safety") {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("出力安全ガード", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    ToggleRow(
                        title = "イヤホン・Bluetooth 接続時のみ有効",
                        subtitle = "本体スピーカーに切り替わった際は自動で 0.0 dB（パススルー）に戻します",
                        checked = s.headphoneOnlyGuard,
                        onCheckedChange = viewModel::setHeadphoneOnlyGuard,
                    )
                }
            }
        }

        item(key = "permissions") {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("権限とバックグラウンド動作", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(12.dp))

                    ActionRow(
                        icon = Icons.Rounded.LocationOn,
                        title = "位置情報 (GPS)",
                        subtitle = if (checks.locationGranted) "許可済み" else "速度取得に必要です",
                        buttonLabel = if (checks.locationGranted) "OK" else "許可する",
                        enabled = !checks.locationGranted,
                        onClick = onRequestLocation,
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 12.dp),
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )

                    ActionRow(
                        icon = Icons.Rounded.NotificationsActive,
                        title = "通知権限",
                        subtitle = if (checks.notificationGranted) "許可済み" else "常駐サービスのステータス表示に必要です",
                        buttonLabel = if (checks.notificationGranted) "OK" else "許可する",
                        enabled = !checks.notificationGranted,
                        onClick = onRequestNotification,
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 12.dp),
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )

                    ActionRow(
                        icon = Icons.Rounded.BatteryChargingFull,
                        title = "バッテリー最適化の除外",
                        subtitle = if (checks.ignoringBatteryOptimizations) "制限なし（推奨）" else "バックグラウンド停止を防ぐため除外を推奨",
                        buttonLabel = if (checks.ignoringBatteryOptimizations) "設定済み" else "設定する",
                        enabled = !checks.ignoringBatteryOptimizations,
                        onClick = onRequestBatteryOptimization,
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 12.dp),
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )

                    ActionRow(
                        icon = Icons.Rounded.Autorenew,
                        title = "HyperOS / MIUI 自動起動",
                        subtitle = "Xiaomi 端末でバックグラウンド維持を安定させます",
                        buttonLabel = "開く",
                        enabled = true,
                        onClick = onOpenAutostartSettings,
                    )
                }
            }
        }

        item(key = "about") {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("SpeedVolume v0.1.0", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "非root・DynamicsProcessing(session=0) による 50Hz 滑らか補間エンジン。通知シェードのクイック設定タイル「速度連動音量」からも ON/OFF できます。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    buttonLabel: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        OutlinedButton(
            onClick = onClick,
            enabled = enabled,
            shape = RoundedCornerShape(12.dp),
        ) {
            Text(buttonLabel)
        }
    }
}

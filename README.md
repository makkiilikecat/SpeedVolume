# SpeedVolume

Android 向けの非 root 速度連動ボリュームアプリです。GPS 速度（およびトンネル内での加速度振動補完）に応じて、YouTube や音楽アプリなどのメディア音量を **50Hz 補間で滑らかに自動調整** します。

## 特徴

- **非 root・Shizuku 不要**: Android 9+ 標準の `DynamicsProcessing`（グローバル出力 `session = 0`）を使用し、OS の 15 段階音量ステップに縛られない連続 dB 制御を実現
- **50Hz スムーズ補間**: 1Hz の速度推定に対して 20ms 間隔で目標ゲインへ追従し、段差やノイズのない自然な音量変化
- **減衰ベース推奨設計**: 停車時に絞って（例 `-6.0 dB`）加速時に `0.0 dB` へ戻すことで、音割れ・クリッピングを防止（ブースト併用時は `-1.0 dBFS` リミッターを適用、安全上限 `+3.0 dB`）
- **トンネル内ハイブリッド補完**: GPS が 5 秒以上途絶えた場合、線形加速度センサー（`TYPE_LINEAR_ACCELERATION`）の振動 RMS から走行・停車を推定し、進入直前速度で上限クランプしながら滑らかに維持／減衰
- **出力安全ガード**: デフォルトでイヤホン・Bluetooth 接続時のみ有効にし、本体スピーカーへ切り替わった際は自動で `0.0 dB`（パススルー）へ復帰
- **机上テスト機能**: 移動せずに仮想速度スライダーや減衰スイープ（`0 → -8 dB → 0`）で動作・滑らかさを確認可能
- **クイック設定タイル**: 通知シェードから 1 タップで ON / OFF

## 動作要件

- **Android**: 9.0 (API 28) 以上（開発・実機検証は Android 15 / HyperOS 2.0, Xiaomi 13T Pro）
- **権限**:
  - `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION`（GPS 速度取得）
  - `MODIFY_AUDIO_SETTINGS`（`DynamicsProcessing` アタッチ）
  - `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_LOCATION` / `FOREGROUND_SERVICE_SPECIAL_USE`
  - `POST_NOTIFICATIONS`（常駐サービスのステータス表示）

> **注意**: `DynamicsProcessing` のグローバルセッション（`session = 0`）の挙動は端末や ROM、Bluetooth 出力経路によって異なる場合があります。また、端末標準のサウンドエフェクト機能（Xiaomi Sound / Dolby Atmos 等）と競合する場合があります。

## アーキテクチャ

```text
app/src/main/java/dev/makkii/speedvolume/
├── audio/
│   ├── AudioRouteMonitor.kt   # 出力経路監視（BT A2DP / BLE / USB / 有線 / スピーカー）
│   └── GainEngine.kt          # DynamicsProcessing(session=0) + Limiter 制御
├── data/
│   ├── SpeedVolumeSettings.kt # 設定モデル・プリセット・速度→ゲイン変換
│   └── SettingsRepository.kt  # SharedPreferences + StateFlow 永続化
├── engine/
│   └── SpeedEstimator.kt      # GPS 速度推定 + トンネル内加速度振動補完
├── service/
│   ├── SpeedVolumeService.kt  # 50Hz 補間制御ループ・動的 FGS タイプ管理
│   └── SpeedVolumeTileService.kt # クイック設定タイル
├── system/
│   └── PowerUtils.kt          # バッテリー最適化除外・Xiaomi 自動起動ショートカット
└── ui/
    ├── SpeedVolumeApp.kt      # 3 タブ構成（モニター / カーブ調整 / 設定）
    ├── MonitorScreen.kt       # ライブメトリクス・Canvas カーブ・机上テスト
    ├── TuningScreen.kt        # プリセット・速度/ゲインスライダー・応答性設定
    ├── SettingsScreen.kt      # 出力ガード・権限・バックグラウンド設定
    └── theme/Theme.kt         # Material 3 ライト / ダークテーマ
```

## ビルド方法

JDK 17 以上および Android SDK（compileSdk 36）が必要です。

```bash
./gradlew assembleDebug
```

生成された APK は `app/build/outputs/apk/debug/app-debug.apk` に出力されます。

## ライセンス

[MIT License](LICENSE)

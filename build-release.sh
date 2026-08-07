#!/bin/bash
# 构建 release 64位 APK，安装到设备并启动
set -e

PROJECT_DIR="$(cd "$(dirname "$0")" && pwd)"
PACKAGE="com.apecoder.fast"
ACTIVITY="com.apecoder.fast/.Activity.MainActivity"
APK_PATH="$PROJECT_DIR/app/build/outputs/apk/release/app-release.apk"

cd "$PROJECT_DIR"

echo "========== 1/3 构建 Release APK (arm64-v8a) =========="
./gradlew assembleRelease
echo ""

if [ ! -f "$APK_PATH" ]; then
    echo "❌ APK 文件未找到: $APK_PATH"
    exit 1
fi

APK_SIZE=$(du -h "$APK_PATH" | cut -f1)
echo "✅ APK 构建成功: $APK_PATH ($APK_SIZE)"
echo ""

echo "========== 2/3 安装到设备 =========="
adb install -r "$APK_PATH"
echo ""

echo "========== 3/3 启动应用 =========="
adb shell am start -n "$ACTIVITY"
echo ""

echo "🎉 完成！$PACKAGE 已启动"

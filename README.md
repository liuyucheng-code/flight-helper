# 航班助手 FlightLog

一个极简的起飞记录 App。点日历上的某天记一次起飞，日历下方看统计。

纯原生 Android，无第三方依赖，APK 只有 29 KB。

## 功能

- **记录**：点日期格子 +1，长按 −1，减到 0 自动清除
- **日历**：有记录的日子显示 `×N`，今天描边标出
- **统计**：本周起飞、本月起飞、本年起飞、距上次起飞天数
- **主题**：内置 10 套配色，切换即时生效并记忆
- **数据**：本地存储（SharedPreferences），支持导出/导入 JSON 备份

## 安装

从 [Releases](../../releases) 下载最新 APK，允许「未知来源」安装即可。

要求 Android 8.0（API 26）及以上。

## 构建

不依赖 Gradle，直接用 SDK 命令行工具链（aapt2 + javac + d8 + zipalign + apksigner）。

前置条件：

- JDK 17
- Android SDK：build-tools 34.0.0、platform android-35

把 SDK 放到项目根目录的 `sdk/` 下，使路径如下：

```
sdk/
├── build-tools/34.0.0/
├── platforms/android-35/android.jar
└── jdk-17.0.2/
```

然后执行：

```bash
./build.sh
```

产物为 `build/app-release.apk`。

首次构建会在 `keys/flightlog.jks` 自动生成自签名密钥。**请自行备份该文件**，后续版本必须用同一密钥签名，否则无法覆盖安装。

签名密码通过环境变量覆盖：

```bash
FLIGHTLOG_KS_PASS=你的密码 ./build.sh
```

## 数据结构

单文件 JSON，导入导出格式一致：

```json
{
  "version": 1,
  "days": {
    "2026-12-04": {
      "count": 2,
      "items": []
    }
  }
}
```

`items` 为每次航班的明细预留槽位。当前版本只写 `count`，后续要记录航班号、起降地、时刻、备注等，直接往 `items` 数组填充即可，无需改动存储结构和导入导出格式。

## 原型

`prototype.html` 是设计阶段的 HTML 原型，浏览器直接打开可交互预览。

## 许可

MIT

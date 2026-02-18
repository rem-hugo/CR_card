# AGENTS_CN.md - 开发指南

## 项目概述

这是一个使用 Kotlin 编写的 Android 应用程序，提供悬浮窗截图服务。使用 AndroidX 库，遵循标准 Android 开发规范。

## 构建命令

### Gradle 任务

```bash
# 构建调试版 APK
./gradlew assembleDebug

# 构建发布版 APK
./gradlew assembleRelease

# 清理构建
./gradlew clean

# 指定变体构建
./gradlew assembleDebug --info
```

### 运行测试

```bash
# 运行所有单元测试
./gradlew test

# 运行单个单元测试类
./gradlew test --tests "com.example.myapplication.ExampleUnitTest"

# 运行单个单元测试方法
./gradlew test --tests "com.example.myapplication.ExampleUnitTest.addition_isCorrect"

# 运行设备/模拟器上的仪器化测试
./gradlew connectedAndroidTest

# 运行单个仪器化测试
./gradlew connectedAndroidTest --tests "com.example.myapplication.ExampleInstrumentedTest"

# 带覆盖率运行测试
./gradlew testDebugUnitTestCoverage
```

### 代码检查

```bash
# 运行 Android lint
./gradlew lint

# 仅对调试变体运行 lint
./gradlew lintDebug

# 检查 lint 错误并构建（若无错误）
./gradlew lintDebug assembleDebug
```

## 代码规范

### 语言版本
- Kotlin 1.9.x（Gradle 中配置）
- Java 11 用于源码和目标兼容性

### 导入组织
按以下顺序组织导入（各组之间不空行）：
1. Android 框架导入（`android.*`）
2. Java/Javax 导入
3. Kotlin 标准库（`kotlin.*`）
4. 第三方库
5. AndroidX 导入（`androidx.*`）
6. 应用/项目导入

示例：
```kotlin
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.example.myapplication.FloatingWindowService
```

### 命名规范

| 元素 | 规范 | 示例 |
|------|------|------|
| 类名 | PascalCase | `MainActivity`、`FloatingWindowService` |
| 函数 | camelCase | `requestMediaProjection()`、`initWindow()` |
| 变量 | camelCase | `windowManager`、`floatingView`、`isCapturing` |
| 常量（companion object） | UPPER_SNAKE_CASE | `NOTIFICATION_ID`、`CHANNEL_ID` |
| 私有常量 | private const val | `private const val INVALID_CODE = Int.MIN_VALUE` |
| 布局 ID | snake_case | `@+id/screenshot_image`、`@+id/main` |
| 资源文件 | snake_case | `activity_main.xml`、`floating_window.xml` |

### Kotlin 特定规范

#### 空安全
- 优先使用可空类型和安全调用（`?.`）以及 Elvis 操作符（`?:`）
- 使用 `let` 进行空检查：`data?.let { ... }`
- 避免使用 `!!`，除非确信值非空

```kotlin
// 推荐
val x = params?.x ?: 0
data?.let { process(it) }

// 避免
val x = params!!.x
```

#### Companion Object
使用 companion object 存放静态成员和常量：
```kotlin
companion object {
    const val NOTIFICATION_ID = 1
    const val CHANNEL_ID = "floating_window_channel"
    
    private var projectionResultCode: Int = INVALID_CODE
}
```

#### 属性访问
- 使用属性语法：`params?.x = value` 而非 `params?.setX(value)`
- 监听器使用点号：`floatingView.setOnTouchListener` 可以简写为 `floatingView.onTouchListener`

#### 可见性修饰符
- 实现细节使用 `private`
- API 使用 `public`（默认）
- 除非构建库模块，否则避免使用 `internal`

### 错误处理

- 对可能抛出异常的操作使用 try-catch
- 使用 `e.printStackTrace()` 记录错误用于调试
- 通过 Toast 显示用户友好的错误信息：
```kotlin
try {
    windowManager?.addView(floatingView, params)
} catch (e: Exception) {
    e.printStackTrace()
    Toast.makeText(this, "错误: ${e.message}", Toast.LENGTH_SHORT).show()
}
```

- 显式处理空检查，而非捕获 NullPointerException

### Android 特定规范

#### 版本兼容性
- 使用 API 24+ 功能前始终检查 `Build.VERSION.SDK_INT`
- 需要向后兼容时谨慎使用 `@Suppress("DEPRECATION")`
```kotlin
if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
    context.startForegroundService(intent)
} else {
    context.startService(intent)
}
```

#### Service 实现
- 对启动的服务，`onBind()` 返回 `null`
- 使用 `START_NOT_STICKY` 让服务不会自动重启
- API 26+ 必须创建通知渠道

#### Window Manager
- API 26+ 使用 `TYPE_APPLICATION_OVERLAY`
- 旧版 API 使用 `TYPE_PHONE` 并添加 `@Suppress("DEPRECATION")`

### 资源规范

#### 布局
- 尽可能使用 ConstraintLayout 作为根布局
- 使用有意义的 ID：`screenshot_image`、`stop_button`
- 在 `dimens.xml` 中定义尺寸以保持一致性
- 用户可见文本使用字符串资源（不要硬编码中文）

#### 字符串
外部化所有用户可见字符串：
```xml
<!-- res/values/strings.xml -->
<string name="notification_title">悬浮窗服务运行中</string>
<string name="notification_text">显示屏幕中心区域截图</string>
```

#### Drawable
- 尽可能使用矢量 drawable
- 遵循命名规范：`ic_launcher_foreground`、`ic_stop`

### 测试规范

#### 单元测试
- 放在 `app/src/test/java/`
- 使用 JUnit 4 和 `@Test` 注解
- 命名规范：`[方法名]_isCorrect` 或 `test[方法名]`

```kotlin
@Test
fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
}
```

#### 仪器化测试
- 放在 `app/src/androidTest/java/`
- 使用 AndroidJUnitRunner
- 使用 Espresso 进行 UI 交互

### 项目结构

```
app/src/main/
├── java/com/example/myapplication/
│   ├── MainActivity.kt
│   └── FloatingWindowService.kt
├── res/
│   ├── layout/
│   ├── values/
│   ├── drawable/
│   └── AndroidManifest.xml
└── AndroidManifest.xml
```

### 常用 Gradle 任务参考

| 任务 | 用途 |
|------|------|
| `./gradlew tasks` | 列出所有可用任务 |
| `./gradlew dependencies` | 显示依赖树 |
| `./gradlew buildEnvironment` | 显示构建环境 |
| `./gradlew wrapper` | 更新 Gradle 包装器 |

## Windows 环境注意事项

本项目在 Windows 环境下开发，使用 PowerShell 作为终端。请注意以下差异：

### 不支持的 Unix 命令

PowerShell 不支持以下常见的 Unix 命令，请使用替代方案：

| Unix 命令 | PowerShell 替代方案 |
|-----------|---------------------|
| `head -n 50` | `Select-Object -First 50` 或直接省略（gradlew 输出会自动截断） |
| `tail -n 50` | `Select-Object -Last 50` |
| `grep "pattern"` | `Select-String "pattern"` |
| `cat file.txt` | `Get-Content file.txt` |

### 推荐做法

- 运行 Gradle 任务时，直接使用 `./gradlew <task>` 而不附加 `head` 等管道命令
- 如需限制输出，使用 `--quiet` 参数减少日志输出
- 编译检查优先使用 `./gradlew compileDebugKotlin` 而非 `lintDebug`（lint 可能报告项目原有的 API 兼容性问题）

# AGENTS.md - Developer Guide for MyApplication

## Project Overview

This is an Android application written in Kotlin that provides a floating window service for screen capture. The app uses AndroidX libraries and follows standard Android development practices.

## Build Commands

### Gradle Tasks

```bash
# Build debug APK
./gradlew assembleDebug

# Build release APK
./gradlew assembleRelease

# Clean build
./gradlew clean

# Build with specific variant
./gradlew assembleDebug --info
```

### Running Tests

```bash
# Run all unit tests
./gradlew test

# Run a single unit test class
./gradlew test --tests "com.example.myapplication.ExampleUnitTest"

# Run a single unit test method
./gradlew test --tests "com.example.myapplication.ExampleUnitTest.addition_isCorrect"

# Run instrumented tests (on device/emulator)
./gradlew connectedAndroidTest

# Run a single instrumented test
./gradlew connectedAndroidTest --tests "com.example.myapplication.ExampleInstrumentedTest"

# Run tests with coverage
./gradlew testDebugUnitTestCoverage
```

### Linting

```bash
# Run Android lint
./gradlew lint

# Run lint on debug variant only
./gradlew lintDebug

# Check for lint errors and build if none found
./gradlew lintDebug assembleDebug
```

## Code Style Guidelines

### Language Version
- Kotlin 1.9.x (as configured in Gradle)
- Java 11 for source/target compatibility

### Import Organization
Organize imports in the following order (no blank lines between groups):
1. Android framework imports (`android.*`)
2. Java/Javax imports
3. Kotlin standard library (`kotlin.*`)
4. Third-party libraries
5. AndroidX imports (`androidx.*`)
6. Application/Project imports

Example:
```kotlin
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.example.myapplication.FloatingWindowService
```

### Naming Conventions

| Element | Convention | Example |
|---------|------------|---------|
| Classes | PascalCase | `MainActivity`, `FloatingWindowService` |
| Functions | camelCase | `requestMediaProjection()`, `initWindow()` |
| Variables | camelCase | `windowManager`, `floatingView`, `isCapturing` |
| Constants (companion object) | UPPER_SNAKE_CASE | `NOTIFICATION_ID`, `CHANNEL_ID` |
| Private constants | private const val | `private const val INVALID_CODE = Int.MIN_VALUE` |
| Layout IDs | snake_case | `@+id/screenshot_image`, `@+id/main` |
| Resource files | snake_case | `activity_main.xml`, `floating_window.xml` |

### Kotlin-Specific Guidelines

#### Null Safety
- Prefer nullable types with safe calls (`?.`) and elvis operator (`?:`)
- Use `let` for null checks: `data?.let { ... }`
- Avoid `!!` unless absolutely certain value is non-null

```kotlin
// Good
val x = params?.x ?: 0
data?.let { process(it) }

// Avoid
val x = params!!.x
```

#### Companion Object
Use companion object for static members and constants:
```kotlin
companion object {
    const val NOTIFICATION_ID = 1
    const val CHANNEL_ID = "floating_window_channel"
    
    private var projectionResultCode: Int = INVALID_CODE
}
```

#### Property Access
- Use property syntax: `params?.x = value` instead of `params?.setX(value)`
- Use `.` for property access: `floatingView.setOnTouchListener` is fine for listeners

#### Visibility Modifiers
- Use `private` for implementation details
- Use `public` (default) for API
- Avoid `internal` unless building library modules

### Error Handling

- Use try-catch for operations that may throw exceptions
- Log errors with appropriate context using `e.printStackTrace()` for debugging
- Show user-friendly error messages via Toast:
```kotlin
try {
    windowManager?.addView(floatingView, params)
} catch (e: Exception) {
    e.printStackTrace()
    Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
}
```

- Handle null checks explicitly rather than catching NullPointerException

### Android-Specific Guidelines

#### Version Compatibility
- Always check `Build.VERSION.SDK_INT` before using API 24+ features
- Use `@Suppress("DEPRECATION")` sparingly when backward compatibility is needed```kotlin
if

 (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
    context.startForegroundService(intent)
} else {
    context.startService(intent)
}
```

#### Service Implementation
- Return `null` from `onBind()` for started services
- Use `START_NOT_STICKY` for services that should not auto-restart
- Always create notification channel for API 26+

#### Window Manager
- Use `TYPE_APPLICATION_OVERLAY` for API 26+
- Use `TYPE_PHONE` with `@Suppress("DEPRECATION")` for older APIs

### Resource Guidelines

#### Layouts
- Use ConstraintLayout as root where possible
- Use meaningful IDs: `screenshot_image`, `stop_button`
- Define dimensions in `dimens.xml` for consistency
- Use string resources for user-facing text (not hardcoded Chinese)

#### Strings
Externalize all user-facing strings:
```xml
<!-- res/values/strings.xml -->
<string name="notification_title">悬浮窗服务运行中</string>
<string name="notification_text">显示屏幕中心区域截图</string>
```

#### Drawables
- Use vector drawables when possible
- Follow naming: `ic_launcher_foreground`, `ic_stop`

### Testing Guidelines

#### Unit Tests
- Place in `app/src/test/java/`
- Use JUnit 4 with `@Test` annotation
- Follow naming: `[MethodName]_isCorrect` or `test[MethodName]`

```kotlin
@Test
fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
}
```

#### Instrumented Tests
- Place in `app/src/androidTest/java/`
- Use AndroidJUnitRunner
- Use Espresso for UI interactions

### Project Structure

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

### Common Gradle Tasks Reference

| Task | Purpose |
|------|---------|
| `./gradlew tasks` | List all available tasks |
| `./gradlew dependencies` | Show dependency tree |
| `./gradlew buildEnvironment` | Show build environment |
| `./gradlew wrapper` | Update Gradle wrapper |

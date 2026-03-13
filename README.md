# ZimParks POS Mobile Application

A native Android Point of Sale (POS) mobile application for the Zimbabwe Parks and Wildlife Management Authority (ZimParks). Built with Jetpack Compose and Kotlin.

---

## 🛠️ Tech Stack

| Layer | Technology |
|---|---|
| Language | Kotlin |
| UI | Jetpack Compose |
| Architecture | MVVM + Clean Architecture |
| Navigation | Navigation Compose |
| Dependency Injection | Hilt (Dagger) |
| Networking | Retrofit + OkHttp |
| Token Storage | DataStore Preferences |
| Local Database | Room |
| Image Loading | Coil |
| Async | Kotlin Coroutines + StateFlow |

---

## 🏗️ Architecture

```
com.zimparkspos.mobile/
├── core/
│   ├── network/          # Retrofit setup, interceptors
│   ├── session/          # DataStore (JWT token, user session)
│   └── utils/            # Extensions, constants, formatters
├── data/
│   ├── remote/           # API service interfaces + DTOs
│   │   ├── api/
│   │   └── dto/
│   └── repository/       # Repository implementations
├── domain/
│   ├── model/            # Clean domain models
│   ├── repository/       # Repository interfaces
│   └── usecase/          # Business logic
├── presentation/
│   ├── auth/             # Login screen
│   ├── dashboard/        # Dashboard screen
│   ├── transaction/      # Create transaction
│   ├── history/          # Transaction history
│   ├── customers/        # Customer management
│   ├── creditnote/       # Credit notes
│   └── reports/          # Reports
├── di/                   # Hilt dependency injection modules
├── navigation/           # NavGraph + NavRoutes
└── MainActivity.kt
```

---

## ⚙️ Prerequisites

- Android Studio Hedgehog or later
- JDK 17
- Android SDK API 26+

---

## 🔧 Setup & Installation

1. **Clone the repository**
```bash
git clone https://github.com/your-org/zimparks-pos-mobile.git
cd zimparks-pos-mobile
```

2. **Open in Android Studio**
```
File → Open → Select the project folder
```

3. **Configure the API Base URL**

In `di/NetworkModule.kt`, update the base URL:
```kotlin
// For emulator development
.baseUrl("http://10.0.2.2:8080/api/")

// For real device (use your machine's local IP)
.baseUrl("http://192.168.x.x:8080/api/")

```

4. **Sync Gradle**
```
File → Sync Project with Gradle Files
```

5. **Run the app**
```
Run → Run 'app'
```
---

## 📄 License

TODO: Add license information. 

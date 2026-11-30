# SmartWaste IoT - Sistema de Gestión Inteligente de Residuos

[![Android](https://img.shields.io/badge/Platform-Android-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://developer.android.com/)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0.0-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Firebase](https://img.shields.io/badge/Backend-Firebase%20Firestore-FFCA28?style=for-the-badge&logo=firebase&logoColor=black)](https://firebase.google.com/)
[![ESP32](https://img.shields.io/badge/Hardware-ESP32%20IoT-E7352C?style=for-the-badge&logo=espressif&logoColor=white)](https://www.espressif.com/)

Aplicación móvil nativa en **Kotlin** y **Jetpack Compose** para el monitoreo, control telemétrico y supervisión en tiempo real de contenedores inteligentes de basura (*Smart Waste Bins*), desarrollada para la **Evaluación 3 de IoT**.

---

## 📋 Descripción del Proyecto

El sistema **SmartWaste** resuelve la problemática de la saturación no controlada de residuos y la degradación ambiental en campus e instalaciones institucionales. Mediante la integración de un nodo IoT basado en **ESP32**, sensores ambientales/mecánicos y la nube de **Firebase**, la aplicación permite al personal operativo y a la supervisión:

1. **Monitorear en tiempo real** el nivel volumétrico de llenado (HC-SR04), calidad del aire/gases en descomposición (MQ) y temperatura/humedad relativa (DHT11).
2. **Controlar actuadores remotos**: Apertura de tapa por servomotor (SG90), modo de mantenimiento/limpieza continuo y advertencias sonoras (Buzzer).
3. **Gestión de contingencias críticas**: Detección inmediata de volcamientos o vandalismo mediante sensor de inclinación (KY-027).
4. **Trazabilidad y Supervisión**: Registro histórico inmutable de vaciados, cálculo de KPIs de turno, alertas urgentes de despacho y ajuste de umbrales operativos.

---

## 🏛️ Arquitectura del Sistema

El proyecto sigue una arquitectura **MVVM (Model-View-ViewModel)** reactiva con patrón Repository y flujos asíncronos mediante **Kotlin Coroutines** y **StateFlow**.

```mermaid
graph TD
    subgraph Capa_Presentacion ["Capa de Presentación (UI & ViewModel)"]
        UI["Jetpack Compose UI Screens\n(Dashboard, Actuators, Supervisor, etc.)"]
        VM["WasteBinViewModel / AuthViewModel\n(StateFlow, CoroutineScope)"]
        UI <--> VM
    end

    subgraph Capa_Datos ["Capa de Datos (Data & Repository)"]
        Repo["WasteBinRepository / AuthRepository"]
        Models["Data Models (TelemetryData, User, WasteHistoryItem)"]
        VM <--> Repo
        Repo --- Models
    end

    subgraph Modos_Conectividad ["Modos de Conectividad Híbrida"]
        Cloud["Google Cloud Firestore\n(Sincronización en la Nube / Escucha Reactiva)"]
        LocalRest["ESP32 SoftAP / Wi-Fi Local\n(API REST HTTP 192.168.4.1)"]
        Mock["Modo Simulación\n(Telemetría dinámica para demostraciones)"]
        Repo --> Cloud
        Repo --> LocalRest
        Repo --> Mock
    end

    subgraph Hardware_IoT ["Nodo IoT Físico (ESP32)"]
        Sensors["Sensores: HC-SR04, DHT11, MQ Gas, KY-027, FC-51"]
        Actuators["Actuadores: SG90 Servo, Buzzer, Pantalla TFT"]
        LocalRest <--> Hardware_IoT
        Cloud <--> Hardware_IoT
    end
```

---

## 🔌 Especificaciones de Hardware Integrado

| Componente | Tipo | Función en el Contenedor | Pin ESP32 / Interfaz |
| :--- | :--- | :--- | :--- |
| **HC-SR04** | Sensor Ultrasónico | Medición de distancia y cálculo del porcentaje de llenado (0 - 100%) | GPIO 5 (Trig) / GPIO 18 (Echo) |
| **DHT11** | Sensor Digital | Medición de temperatura (°C) y humedad ambiente (%) para predecir descomposición | GPIO 4 |
| **MQ Sensor** | Sensor Analógico | Detección de gases nocivos y compuestos orgánicos volátiles (Línea base dinámica) | GPIO 34 (ADC) |
| **KY-027** | Sensor de Inclinación | Detección de caída o manipulación indebida (Alarma de Volcamiento) | GPIO 19 |
| **FC-51** | Sensor IR Proximidad | Detección frontal de manos/usuarios para apertura sin contacto | GPIO 35 |
| **SG90** | Servomotor PWM | Mecanismo de apertura/cierre de la compuerta superior (90°) | GPIO 23 |
| **Buzzer Activo** | Alarma Sonora | Emisión de avisos acústicos, pitido de prueba y alertas de seguridad | GPIO 33 |
| **TFT Display** | Pantalla Local | Visualización de telemetría y códigos de estado directamente en el basurero | SPI (Nodo 2) |

---

## 📱 Módulos y Funcionalidades de la Aplicación

### 1. Autenticación y Control de Acceso Basado en Roles (RBAC)
* **Roles soportados:** `personal_aseo` (Operador en terreno) y `supervisor` (Gestión de campus).
* **Proveedores:** Firebase Authentication (Correo/Contraseña y Google Sign-In con One-Tap).
* **Mecanismo Offline Fallback:** Permite el inicio de sesión y pruebas operativas ante caídas de enlace de red.

### 2. Panel Principal (Dashboard)
* Indicador visual del nivel de saturación con código de colores según umbrales (Verde < 60%, Amarillo 60-85%, Rojo > 85%).
* Estado en vivo de sensores ambientales: Temperatura, Humedad y Clasificación de Calidad del Aire.
* Accesos directos para: Apertura temporal (4 segundos), Modo Limpieza y Registro de Vaciado.

### 3. Control de Actuadores y Diagnóstico
* Conmutación de sensores en caliente (habilitación del sensor infrarrojo de proximidad).
* Disparo de diagnóstico sonoro y prueba de movimiento del servomotor.
* Lectura raw de señales de sensores para calibración de línea base.

### 4. Protocolo de Alarma Crítica (Anti-Volcamiento)
* Redirección forzada automática a la pantalla de emergencia si el sensor KY-027 reporta volcamiento.
* Bloqueo de actuadores por seguridad, alarma sonora intermitente y reseteo remoto verificado una vez reincorporado el contenedor.

### 5. Consola de Supervisión y Analítica
* Cuadrícula de KPIs del turno: Total de vaciados hoy, nivel actual de saturación, tiempo transcurrido desde el último retiro y diagnóstico general.
* Despacho de alerta prioritaria de vaciado con notificación en tiempo real a las terminales del personal de aseo.
* Registro cronológico auditable con usuario, hora y volumen previo retirado.
* Configuración remota de umbrales de alerta y opción de silenciar avisos sonoros de campus.

---

## 🌐 Endpoints de Comunicación Local (ESP32 REST API)

Cuando la aplicación opera en modo **Direct Wi-Fi / SoftAP** (`192.168.4.1`), interactúa con el servidor web embebido mediante los siguientes endpoints:

| Método | Endpoint | Cabeceras | Descripción |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/telemetria` | `X-API-Key: <key>` | Obtiene el estado actual de todos los sensores en formato JSON. |
| `POST` | `/api/apertura` | `Content-Type: application/json` | Solicita apertura temporal de compuerta (payload: `{"segundos": 4}`). |
| `POST` | `/api/modo_limpieza` | `Content-Type: application/json` | Enclava la tapa en 90° para labores de mantenimiento (payload: `{"activo": true/false}`). |
| `POST` | `/api/buzzer` | `Content-Type: application/json` | Ejecuta un tono de prueba o silencia la señal acústica. |
| `POST` | `/api/vaciado` | `Content-Type: application/json` | Registra el vaciado en el dispositivo para reiniciar conteos y pantalla TFT. |

---

## 🗄️ Estructura de Datos en Firebase Firestore

```
dispositivos/
  └── basurero_talca_01/
        ├── telemetria/actual             # Telemetría en tiempo real sincronizada
        ├── comandos/apertura             # Eventos de apertura remota
        ├── comandos/modo_limpieza        # Estado del modo mantenimiento
        ├── comandos/buzzer               # Activación de avisos acústicos
        ├── comandos/alerta_urgente       # Despacho prioritario generado por Supervisor
        ├── configuracion/parametros      # Umbrales operativos y volumen de alarma
        └── historial_vaciados/           # Colección con bitácora de retiros
```

---

## 📂 Estructura del Proyecto

```
03_Codigo_Fuente_Android/
├── app/
│   ├── src/main/
│   │   ├── AndroidManifest.xml
│   │   ├── java/cl/inacap/smartwaste/
│   │   │   ├── MainActivity.kt
│   │   │   ├── data/
│   │   │   │   ├── model/           # TelemetryData, User, WasteHistoryItem
│   │   │   │   └── repository/      # AuthRepository, WasteBinRepository
│   │   │   ├── ui/
│   │   │   │   ├── navigation/      # NavGraph, Screen routes
│   │   │   │   ├── screens/         # Dashboard, Actuators, Supervisor, Alarm, etc.
│   │   │   │   └── theme/           # Color, Components, Theme, Typography
│   │   │   └── viewmodel/           # WasteBinViewModel, AuthViewModel
│   │   └── res/                     # Strings, Temas y Recursos XML
│   ├── build.gradle.kts
│   └── google-services.json
├── gradle/
│   └── libs.versions.toml           # Declaración de dependencias Version Catalogs
├── build.gradle.kts
├── settings.gradle.kts
└── README.md
```

---

## 🛠️ Requisitos de Compilación e Instalación

* **Android Studio:** Hedgehog (2023.1.1) o superior (Ladybug / Koala recomendado).
* **JDK:** Java Development Kit 17.
* **Android SDK:**
  * `minSdkVersion`: **26** (Android 8.0 Oreo)
  * `compileSdkVersion`: **34** (Android 14)
  * `targetSdkVersion`: **34**
* **Gradle:** 8.x con Compose Compiler habilitado.

### Pasos para compilar:

1. Clonar el repositorio:
   ```bash
   git clone https://github.com/javisepualc/eva3iot.git
   cd eva3iot
   ```
2. Abrir el proyecto en Android Studio.
3. Asegurar que el archivo `local.properties` apunte correctamente a la ruta local del Android SDK:
   ```properties
   sdk.dir=C\:\\Users\\<TuUsuario>\\AppData\\Local\\Android\\Sdk
   ```
4. Sincronizar Gradle (*Sync Project with Gradle Files*).
5. Compilar y desplegar en dispositivo físico o emulador con Android 8.0+.

---

## 👥 Autores y Contexto Académico

* **Institución:** INACAP
* **Asignatura:** Internet de las Cosas (IoT) - Evaluación 3
* **Proyecto:** Sistema Telemétrico IoT de Gestión y Supervisión de Residuos Urbanos (*SmartWaste*)

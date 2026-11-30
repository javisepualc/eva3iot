# SmartWaste - App Android (Evaluación 3 IoT)

Proyecto de aplicación móvil Android para el control y monitoreo de un basurero inteligente conectado a un ESP32 mediante Firebase y Wi-Fi local.

## Características

- **Monitoreo en tiempo real:** Lectura de nivel de llenado (ultrasonido), temperatura y humedad (DHT11), y sensor de gas/olores.
- **Control del basurero:** Apertura de tapa por servomotor (apertura temporal de 4 segundos y modo limpieza para mantener la tapa abierta).
- **Alarma de volcamiento:** Alerta en pantalla en caso de que el basurero se caiga o incline (sensor KY-027).
- **Gestión por roles:** Vistas y opciones separadas para Personal de Aseo y Supervisor.
- **Historial:** Registro de los vaciados realizados con fecha, hora y usuario responsable.
- **Conexión flexible:** Soporta conexión a la nube mediante Firebase Firestore, conexión directa por Wi-Fi local al ESP32 (IP / SoftAP) o modo demostración/simulado para pruebas.

## Hardware utilizado

- ESP32
- Sensor ultrasónico HC-SR04 (distancia y cálculo de llenado)
- Sensor de temperatura y humedad DHT11
- Sensor de gas MQ
- Sensor de inclinación KY-027
- Sensor infrarrojo FC-51 (apertura por proximidad)
- Servomotor SG90 (apertura de tapa)
- Buzzer activo (avisos sonoros)

## Tecnologías

- Kotlin con Jetpack Compose
- Firebase Authentication y Cloud Firestore
- Arquitectura MVVM con StateFlow y Coroutines

## Cómo ejecutar el proyecto

1. Abrir la carpeta del proyecto en Android Studio.
2. Sincronizar las dependencias con Gradle.
3. Conectar un dispositivo físico Android o iniciar un emulador (Android 8.0 o superior).
4. Ejecutar la aplicación (Run 'app').

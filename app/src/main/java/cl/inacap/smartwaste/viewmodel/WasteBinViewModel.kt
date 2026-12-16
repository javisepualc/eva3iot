package cl.inacap.smartwaste.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.inacap.smartwaste.data.model.TelemetryData
import cl.inacap.smartwaste.data.model.WasteBin
import cl.inacap.smartwaste.data.model.WasteHistoryItem
import cl.inacap.smartwaste.data.repository.WasteBinRepository
import cl.inacap.smartwaste.util.SecurityPolicy
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class ConnectionType {
    DIRECT_WIFI, CLOUD
}

private const val POLL_INTERVAL_MS = 1000L

class WasteBinViewModel(
    private val repository: WasteBinRepository = WasteBinRepository()
) : ViewModel() {

    private val _telemetry = MutableStateFlow(TelemetryData(timestamp = 0L))
    val telemetry: StateFlow<TelemetryData> = _telemetry.asStateFlow()

    private val _history = MutableStateFlow<List<WasteHistoryItem>>(emptyList())
    val history: StateFlow<List<WasteHistoryItem>> = _history.asStateFlow()

    private val _bins = MutableStateFlow<List<WasteBin>>(emptyList())
    val bins: StateFlow<List<WasteBin>> = _bins.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val _isSendingCommand = MutableStateFlow(false)
    val isSendingCommand: StateFlow<Boolean> = _isSendingCommand.asStateFlow()

    // Conexión predeterminada: Wi-Fi Directo hacia el ESP32 (192.168.4.1)
    private val _connectionType = MutableStateFlow(ConnectionType.DIRECT_WIFI)
    val connectionType: StateFlow<ConnectionType> = _connectionType.asStateFlow()

    private val _esp32Ip = MutableStateFlow("192.168.4.1")
    val esp32Ip: StateFlow<String> = _esp32Ip.asStateFlow()

    // Estado de Supervisión y Parámetros de Edificio
    private val _alertaUrgente = MutableStateFlow(false)
    val alertaUrgente: StateFlow<Boolean> = _alertaUrgente.asStateFlow()

    private val _alertaSupervisor = MutableStateFlow("")
    val alertaSupervisor: StateFlow<String> = _alertaSupervisor.asStateFlow()

    private val _umbralAlerta = MutableStateFlow(80)
    val umbralAlerta: StateFlow<Int> = _umbralAlerta.asStateFlow()

    private val _buzzerSilenciado = MutableStateFlow(false)
    val buzzerSilenciado: StateFlow<Boolean> = _buzzerSilenciado.asStateFlow()

    private var pollingJob: Job? = null
    private var cloudJob: Job? = null

    private val observerJobs = mutableListOf<Job>()

    private val authListener = com.google.firebase.auth.FirebaseAuth.AuthStateListener { auth ->
        if (auth.currentUser != null) {
            startFirestoreObservers()
            if (_connectionType.value == ConnectionType.CLOUD) startCloudListener()
        } else {
            observerJobs.forEach { it.cancel() }
            observerJobs.clear()
        }
    }

    init {
        // Iniciar enlace reactivo directo con el ESP32 Gateway (192.168.4.1)
        connectDirectWifi("192.168.4.1")

        // Los listeners de Firestore se (re)inician cada vez que hay una sesión activa:
        // si se crean sin sesión o tras cerrar sesión, las reglas los rechazan y quedan detenidos.
        com.google.firebase.auth.FirebaseAuth.getInstance().addAuthStateListener(authListener)
    }

    private fun startFirestoreObservers() {
        observerJobs.forEach { it.cancel() }
        observerJobs.clear()
        observerJobs += viewModelScope.launch {
            repository.observeBins().collect { list ->
                _bins.value = list
            }
        }

        observerJobs += viewModelScope.launch {
            repository.observeHistory().collect { list ->
                if (list.isNotEmpty()) {
                    _history.value = list
                }
            }
        }

        observerJobs += viewModelScope.launch {
            repository.observeUrgentDisposalAlert().collect { (activa, supervisor) ->
                _alertaUrgente.value = activa
                _alertaSupervisor.value = supervisor
            }
        }

        observerJobs += viewModelScope.launch {
            repository.observeThresholdConfig().collect { (umbral, silenciado) ->
                _umbralAlerta.value = umbral
                _buzzerSilenciado.value = silenciado
            }
        }
    }

    private fun startCloudListener() {
        stopAllJobs()
        _connectionType.value = ConnectionType.CLOUD
        cloudJob = viewModelScope.launch {
            repository.observeTelemetry().collect { data ->
                if (_connectionType.value == ConnectionType.CLOUD) {
                    _telemetry.value = data
                }
            }
        }
    }

    private fun stopAllJobs() {
        cloudJob?.cancel()
        pollingJob?.cancel()
    }

    // Conexión por IP local (HTTP hacia Nodo 2 Gateway ESP32)
    fun connectDirectWifi(ip: String = "192.168.4.1") {
        val cleanIp = if (ip.isBlank()) "192.168.4.1" else ip.trim().removePrefix("http://").removeSuffix("/")
        _esp32Ip.value = cleanIp
        stopAllJobs()
        _connectionType.value = ConnectionType.DIRECT_WIFI
        _feedbackMessage.value = "Conectando al ESP32 (Wi-Fi: SmartWaste_IoT en http://$cleanIp)..."

        pollingJob = viewModelScope.launch {
            var consecutiveFailures = 0
            while (isActive) {
                val result = repository.fetchDirectTelemetry(cleanIp)
                result.onSuccess { data ->
                    if (consecutiveFailures >= 2) {
                        _feedbackMessage.value = "Enlace con el ESP32 restablecido"
                    }
                    consecutiveFailures = 0
                    _telemetry.value = data
                }.onFailure { error ->
                    consecutiveFailures++
                    if (consecutiveFailures == 2) {
                        _telemetry.value = TelemetryData(timestamp = 0L)
                        _feedbackMessage.value = "Sin enlace con el ESP32 (${error.message}). Reintentando..."
                    }
                }
                // Reconexión automática con retroceso exponencial: 1 s en operación normal y
                // hasta 16 s sin enlace, para no gastar batería ni radio en reintentos inútiles.
                val backoff = if (consecutiveFailures == 0) POLL_INTERVAL_MS
                    else (POLL_INTERVAL_MS shl (consecutiveFailures - 1).coerceAtMost(4))
                delay(backoff)
            }
        }
    }

    // Cambiar a escucha en Cloud Firestore
    fun switchToCloud() {
        startCloudListener()
        _feedbackMessage.value = "Modo Nube activado: Sincronizando con Firestore..."
    }

    /**
     * Ejecuta una orden sobre el actuador por el canal activo (Wi-Fi directo o nube) y
     * muestra el resultado REAL de la operación: nunca se informa éxito si el envío falló.
     */
    private fun runCommand(
        pendingMsg: String,
        successMsg: String,
        direct: suspend (ip: String) -> Result<Unit>,
        cloud: suspend () -> Result<Unit>,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSendingCommand.value = true
            _feedbackMessage.value = pendingMsg

            // Intento prioritario por HTTP directo al ESP32 (modo local / SoftAP)
            val directResult = direct(_esp32Ip.value)
            val result = if (directResult.isSuccess) {
                directResult
            } else if (_connectionType.value == ConnectionType.CLOUD) {
                cloud()
            } else {
                directResult
            }

            _isSendingCommand.value = false
            result.onSuccess {
                onSuccess()
                _feedbackMessage.value = successMsg
            }.onFailure { error ->
                _feedbackMessage.value = "Sin enlace con el ESP32. Conéctate a la Wi-Fi 'SmartWaste_IoT' (clave: Sw-Talca#2026!iot)"
            }
        }
    }

    // Comando para abrir la tapa del basurero
    fun triggerLidOpening(seconds: Double = 4.0) = runCommand(
        pendingMsg = "Enviando orden de apertura al ESP32...",
        successMsg = "Orden recibida: tapa abriendo (${seconds.toInt()}s)",
        direct = { ip -> repository.sendDirectCommand(ip, "abrir", "{\"accion\":\"ABRIR_TAPA\"}") },
        cloud = { repository.sendOpenLidCommand(seconds) },
        onSuccess = {
            if (_connectionType.value == ConnectionType.DIRECT_WIFI) {
                _telemetry.value = _telemetry.value.copy(tapaAbierta = true)
            }
        }
    )

    // Activar o desactivar modo limpieza
    fun toggleCleaningMode(enabled: Boolean) = runCommand(
        pendingMsg = if (enabled) "Activando Modo Limpieza..." else "Finalizando Modo Limpieza...",
        successMsg = if (enabled) "Modo Limpieza activado" else "Modo Limpieza finalizado",
        direct = { ip -> repository.sendDirectCommand(ip, if (enabled) "limpieza/activar" else "limpieza/desactivar") },
        cloud = { repository.setCleaningMode(enabled) },
        onSuccess = {
            if (_connectionType.value == ConnectionType.DIRECT_WIFI) {
                _telemetry.value = _telemetry.value.copy(modoLimpieza = enabled, tapaAbierta = enabled)
            }
        }
    )

    // Prueba del zumbador
    fun testBuzzer() = runCommand(
        pendingMsg = "Enviando señal al buzzer...",
        successMsg = "Pitido de prueba emitido en el ESP32",
        direct = { ip -> repository.sendDirectCommand(ip, "buzzer") },
        cloud = { repository.sendBuzzerTest() }
    )

    // Conmutar sensor de proximidad IR (Nodo 1)
    fun toggleProximitySensor(enabled: Boolean) = runCommand(
        pendingMsg = "Actualizando sensor IR...",
        successMsg = if (enabled) "Sensor IR activado" else "Sensor IR desactivado",
        direct = { ip -> repository.sendDirectCommand(ip, if (enabled) "sensores/ir/activar" else "sensores/ir/desactivar") },
        cloud = { repository.setProximitySensor(enabled) }
    )

    // Restablecer alarma de inclinación
    fun confirmReposition() = runCommand(
        pendingMsg = "Restableciendo alarma de inclinación...",
        successMsg = "Alarma de inclinación restablecida",
        direct = { ip -> repository.sendDirectCommand(ip, "reset_volcado") },
        cloud = { repository.resetTiltAlarm() },
        onSuccess = { _telemetry.value = _telemetry.value.copy(volcado = false) }
    )

    // Enviar mensaje o aviso a la pantalla TFT del ESP32 (texto saneado antes de enviarlo)
    fun sendTftMessage(mensaje: String) {
        val limpio = SecurityPolicy.sanitizeDeviceText(mensaje)
        if (limpio.isEmpty()) {
            _feedbackMessage.value = "El aviso no contiene caracteres válidos"
            return
        }
        runCommand(
            pendingMsg = "Enviando aviso a pantalla TFT...",
            successMsg = "Aviso emitido en pantalla TFT: \"$limpio\"",
            direct = { ip ->
                val json = org.json.JSONObject().apply { put("mensaje", limpio) }.toString()
                repository.sendDirectCommand(ip, "mensaje", json)
            },
            cloud = { repository.sendTftMessage(limpio) }
        )
    }

    // Registrar vaciado en el historial
    fun registerDisposal(userName: String, userUid: String) {
        viewModelScope.launch {
            _isSendingCommand.value = true
            val prevFill = _telemetry.value.llenadoPorcentaje

            // Aviso al gateway para reiniciar contador en la TFT (no bloquea el registro)
            val deviceResult = when (_connectionType.value) {
                ConnectionType.DIRECT_WIFI -> repository.sendDirectCommand(_esp32Ip.value, "vaciado")
                ConnectionType.CLOUD -> repository.sendDisposalCommand()
            }

            val result = repository.recordDisposal(userName, userUid, prevFill)
            _isSendingCommand.value = false

            result.onSuccess { synced ->
                if (_alertaUrgente.value) cancelarAlertaUrgente()
                _telemetry.value = _telemetry.value.copy(llenadoPorcentaje = 0)
                val base = if (synced) "Vaciado registrado en la nube ($prevFill%)."
                    else "Vaciado guardado localmente; se sincronizará al recuperar conexión ($prevFill%)."
                _feedbackMessage.value = if (deviceResult.isFailure) "$base Aviso al ESP32 no entregado." else base
            }.onFailure { error ->
                _feedbackMessage.value = "No se pudo registrar el vaciado: ${error.message}"
            }
        }
    }

    // Funciones de Supervisión
    fun solicitarVaciadoUrgente(supervisorNombre: String) {
        viewModelScope.launch {
            _alertaUrgente.value = true
            _alertaSupervisor.value = supervisorNombre
            _feedbackMessage.value = "Alerta prioritaria despachada a personal de aseo."
            repository.setUrgentDisposalAlert(true, supervisorNombre)
        }
    }

    fun cancelarAlertaUrgente() {
        viewModelScope.launch {
            _alertaUrgente.value = false
            _alertaSupervisor.value = ""
            _feedbackMessage.value = "Alerta de vaciado prioritario cancelada."
            repository.setUrgentDisposalAlert(false, "")
        }
    }

    fun setUmbralAlerta(nuevoUmbral: Int) {
        _umbralAlerta.value = nuevoUmbral.coerceIn(50, 100)
    }

    fun toggleBuzzerSede(silenciado: Boolean) {
        _buzzerSilenciado.value = silenciado
    }

    fun guardarParametrosSupervisor() {
        viewModelScope.launch {
            _feedbackMessage.value = "Guardando parámetros de sede en Firestore..."
            val result = repository.updateThresholdConfig(_umbralAlerta.value, _buzzerSilenciado.value)
            result.onSuccess { synced ->
                _feedbackMessage.value = if (synced) "Parámetros de sede guardados en la nube."
                    else "Parámetros guardados localmente; se sincronizarán al reconectar."
            }.onFailure { error ->
                _feedbackMessage.value = "No se pudieron guardar los parámetros: ${error.message}"
            }
        }
    }

    // MÉTODOS CRUD DE CONTENEDORES (FIRESTORE)

    fun addBin(nombre: String, ubicacion: String, tipoResiduo: String, capacidad: Int, umbral: Int) {
        viewModelScope.launch {
            val bin = WasteBin(
                nombre = nombre.trim(),
                ubicacion = ubicacion.trim(),
                tipoResiduo = tipoResiduo,
                capacidadLitros = capacidad,
                umbralAlerta = umbral
            )
            _feedbackMessage.value = crudMessage(repository.addBin(bin), "Contenedor \"$nombre\" registrado")
        }
    }

    fun updateBin(id: String, nombre: String, ubicacion: String, tipoResiduo: String, capacidad: Int, umbral: Int) {
        viewModelScope.launch {
            val bin = WasteBin(
                id = id,
                nombre = nombre.trim(),
                ubicacion = ubicacion.trim(),
                tipoResiduo = tipoResiduo,
                capacidadLitros = capacidad,
                umbralAlerta = umbral
            )
            _feedbackMessage.value = crudMessage(repository.updateBin(bin), "Contenedor \"$nombre\" actualizado")
        }
    }

    fun deleteBin(id: String) {
        viewModelScope.launch {
            _feedbackMessage.value = crudMessage(repository.deleteBin(id), "Contenedor eliminado")
        }
    }

    private fun crudMessage(result: Result<Boolean>, okText: String): String =
        result.fold(
            onSuccess = { synced -> if (synced) "$okText en Firestore" else "$okText (pendiente de sincronizar)" },
            onFailure = { "Operación rechazada: ${it.message}" }
        )

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    override fun onCleared() {
        super.onCleared()
        com.google.firebase.auth.FirebaseAuth.getInstance().removeAuthStateListener(authListener)
        stopAllJobs()
    }
}
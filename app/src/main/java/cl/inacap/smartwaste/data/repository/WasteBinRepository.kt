package cl.inacap.smartwaste.data.repository

import cl.inacap.smartwaste.data.model.TelemetryData
import cl.inacap.smartwaste.data.model.WasteBin
import cl.inacap.smartwaste.data.model.WasteHistoryItem
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import cl.inacap.smartwaste.util.SecurityPolicy
import com.google.firebase.auth.FirebaseAuth
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

class WasteBinRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    private val devicePath = "dispositivos/basurero_talca_01"

    /** Resultado de una escritura: true = confirmada por el servidor, false = en cola local (sin red). */
    private suspend fun writeOrQueue(block: () -> com.google.android.gms.tasks.Task<*>): Result<Boolean> {
        return try {
            val task = block()
            val confirmed = withTimeoutOrNull(CLOUD_TIMEOUT_MS) { task.await(); true }
            // Sin confirmación a tiempo: Firestore mantiene la escritura en su caché persistente
            // en disco y la sincroniza automáticamente al recuperar la conexión.
            Result.success(confirmed == true)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /** Comandos a actuadores: si no se confirman a tiempo se informa como fallo (no se finge éxito). */
    private suspend fun sendCloudCommand(docName: String, data: Map<String, Any?>): Result<Unit> {
        val payload = data + mapOf(
            "timestamp" to System.currentTimeMillis(),
            "ejecutado" to false,
            "emisorUid" to FirebaseAuth.getInstance().currentUser?.uid
        )
        return writeOrQueue { firestore.document("$devicePath/comandos/$docName").set(payload) }
            .mapCatching { confirmed ->
                if (!confirmed) throw Exception("Sin conexión con la nube: la orden no llegó al basurero")
            }
    }

    companion object {
        private const val CLOUD_TIMEOUT_MS = 5000L
        private val _urgentAlertFlow = MutableStateFlow(Pair(false, ""))
        private val _thresholdConfigFlow = MutableStateFlow(Pair(80, false))
        private val _localHistory = mutableListOf<WasteHistoryItem>()
        private val _historyFlow = MutableStateFlow<List<WasteHistoryItem>>(emptyList())
        private val _localBins = mutableListOf<WasteBin>(
            WasteBin(
                id = "bin_01",
                nombre = "Contenedor Pabellón A",
                ubicacion = "Piso 1 - Hall Central",
                tipoResiduo = "Orgánico",
                capacidadLitros = 50,
                umbralAlerta = 80
            ),
            WasteBin(
                id = "bin_02",
                nombre = "Punto Limpio Laboratorios",
                ubicacion = "Piso 2 - Acceso Informática",
                tipoResiduo = "Reciclable",
                capacidadLitros = 75,
                umbralAlerta = 85
            ),
            WasteBin(
                id = "bin_03",
                nombre = "Contenedor Cafetería",
                ubicacion = "Patio Central - Zona Norte",
                tipoResiduo = "General",
                capacidadLitros = 100,
                umbralAlerta = 75
            )
        )
        private val _binsFlow = MutableStateFlow<List<WasteBin>>(_localBins.toList())
    }

    // Suscripción reactiva a la telemetría publicada en Cloud Firestore
    fun observeTelemetry(): Flow<TelemetryData> = callbackFlow {
        var listener: ListenerRegistration? = null
        try {
            val docRef = firestore.document("$devicePath/telemetria/actual")
            listener = docRef.addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(TelemetryData(timestamp = 0L))
                    return@addSnapshotListener
                }
                if (snapshot != null && snapshot.exists()) {
                    val data = snapshot.toObject(TelemetryData::class.java) ?: TelemetryData(timestamp = 0L)
                    trySend(data.sanitized())
                } else {
                    trySend(TelemetryData(timestamp = 0L))
                }
            }
        } catch (e: Exception) {
            trySend(TelemetryData(timestamp = 0L))
        }

        awaitClose {
            listener?.remove()
        }
    }

    private fun gatewayUrl(ipAddress: String, path: String): URL {
        val cleanIp = ipAddress.trim().removePrefix("http://").removeSuffix("/")
        return URL("http://$cleanIp/api/$path")
    }

    // Consulta directa por HTTP al ESP32 (Wi-Fi Local WPA2 / SoftAP 192.168.4.1) con clave de API
    suspend fun fetchDirectTelemetry(ipAddress: String): Result<TelemetryData> = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            conn = (gatewayUrl(ipAddress, "telemetria").openConnection() as HttpURLConnection).apply {
                connectTimeout = 2500
                readTimeout = 2500
                requestMethod = "GET"
                setRequestProperty("Accept", "application/json")
                setRequestProperty("X-API-Key", SecurityPolicy.GATEWAY_API_KEY)
            }

            when (conn.responseCode) {
                200 -> {
                    val response = BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
                    val json = JSONObject(response)
                    val data = TelemetryData(
                        llenadoPorcentaje = json.optInt("llenadoPorcentaje", 0),
                        distanciaCm = json.optDouble("distanciaCm", 0.0),
                        temperatura = json.optDouble("temperatura", 0.0),
                        humedad = json.optDouble("humedad", 0.0),
                        gasADC = json.optInt("gasADC", 0),
                        lineaBaseGas = json.optInt("lineaBaseGas", 0),
                        volcado = json.optBoolean("volcado", false),
                        tapaAbierta = json.optBoolean("tapaAbierta", false),
                        presenciaDetectada = json.optBoolean("presenciaDetectada", false),
                        modoLimpieza = json.optBoolean("modoLimpieza", false),
                        timestamp = System.currentTimeMillis()
                    ).sanitized()
                    Result.success(data)
                }
                401 -> Result.failure(Exception("ESP32 rechazó la clave de API (401)"))
                else -> Result.failure(Exception("HTTP ${conn.responseCode} desde ESP32"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            conn?.disconnect()
        }
    }

    // Envío de comando directo por HTTP al ESP32 (autenticado con X-API-Key)
    suspend fun sendDirectCommand(ipAddress: String, endpoint: String, bodyJson: String = ""): Result<Unit> = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            conn = (gatewayUrl(ipAddress, endpoint).openConnection() as HttpURLConnection).apply {
                connectTimeout = 3000
                readTimeout = 3000
                requestMethod = "POST"
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("X-API-Key", SecurityPolicy.GATEWAY_API_KEY)
            }

            OutputStreamWriter(conn.outputStream).use { it.write(bodyJson.ifEmpty { "{}" }) }

            when (conn.responseCode) {
                in 200..299 -> Result.success(Unit)
                401 -> Result.failure(Exception("ESP32 rechazó la clave de API (401)"))
                else -> Result.failure(Exception("Error HTTP ${conn.responseCode} en comando directo"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            conn?.disconnect()
        }
    }

    // Escucha en tiempo real de la bitácora de vaciados desde Firestore
    // (incluye registros pendientes de sincronizar guardados en la caché local)
    fun observeHistory(): Flow<List<WasteHistoryItem>> = callbackFlow {
        trySend(_historyFlow.value)
        var listener: ListenerRegistration? = null
        try {
            val collRef = firestore.collection("$devicePath/historial_vaciados")
                .orderBy("fechaHora", Query.Direction.DESCENDING)
                .limit(25)

            listener = collRef.addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) {
                    trySend(_historyFlow.value)
                    return@addSnapshotListener
                }
                val list = snapshot.documents.mapNotNull { it.toObject(WasteHistoryItem::class.java) }
                if (list.isNotEmpty()) {
                    _historyFlow.value = list
                }
                trySend(_historyFlow.value)
            }
        } catch (e: Exception) {
            trySend(_historyFlow.value)
        }

        awaitClose {
            listener?.remove()
        }
    }

    // Comando remoto: Abrir tapa (rotar SG90 a 90° durante X segundos)
    suspend fun sendOpenLidCommand(seconds: Double = 4.0): Result<Unit> =
        sendCloudCommand("apertura", mapOf("accion" to "ABRIR_TAPA", "duracionSegundos" to seconds))

    // Comando remoto: Modo Limpieza continuo (tapa trabada a 90°)
    suspend fun setCleaningMode(enabled: Boolean): Result<Unit> =
        sendCloudCommand("modo_limpieza", mapOf("activo" to enabled))

    // Comando remoto: Pitido de prueba en Buzzer
    suspend fun sendBuzzerTest(): Result<Unit> =
        sendCloudCommand("buzzer", mapOf("accion" to "TEST_BEEP"))

    // Habilitar o deshabilitar sensor IR frontal (GPIO 35) del Nodo 1
    suspend fun setProximitySensor(enabled: Boolean): Result<Unit> =
        sendCloudCommand("sensor_ir", mapOf("activo" to enabled))

    // Restablecer alarma de volcamiento (KY-027) tras reposición física
    suspend fun resetTiltAlarm(): Result<Unit> =
        sendCloudCommand("reset_alarma", mapOf("accion" to "RESET_VOLCAMIENTO"))

    // Aviso de texto para la pantalla TFT del Nodo 2
    suspend fun sendTftMessage(texto: String): Result<Unit> =
        sendCloudCommand("mensaje", mapOf("texto" to SecurityPolicy.sanitizeDeviceText(texto)))

    // Notificar al gateway que se vació el contenedor (reinicia contador de aperturas en TFT)
    suspend fun sendDisposalCommand(): Result<Unit> =
        sendCloudCommand("vaciado", mapOf("accion" to "VACIADO"))

    // Guardar nuevo registro de vaciado en Firestore.
    // Devuelve true si el servidor lo confirmó, false si quedó en la caché local pendiente de sincronizar.
    suspend fun recordDisposal(userName: String, userUid: String, prevFill: Int): Result<Boolean> {
        val item = WasteHistoryItem(
            id = "vac_" + System.currentTimeMillis(),
            fechaHora = System.currentTimeMillis(),
            usuarioUid = userUid,
            usuarioNombre = userName,
            porcentajePrevio = prevFill.coerceIn(0, 100),
            duracionMinutos = 2
        )
        _localHistory.add(0, item)
        _historyFlow.value = _localHistory.toList()

        return writeOrQueue {
            firestore.collection("$devicePath/historial_vaciados").document(item.id).set(item)
        }
    }

    // Enviar o cancelar alerta de vaciado urgente desde Supervisor (sincroniza entre teléfonos)
    suspend fun setUrgentDisposalAlert(active: Boolean, supervisorName: String): Result<Boolean> {
        _urgentAlertFlow.value = Pair(active, supervisorName)
        return writeOrQueue {
            firestore.document("$devicePath/comandos/alerta_urgente").set(
                mapOf(
                    "activa" to active,
                    "supervisor" to supervisorName,
                    "timestamp" to System.currentTimeMillis()
                )
            )
        }
    }

    // Escucha reactiva en tiempo real del estado de alerta urgente
    fun observeUrgentDisposalAlert(): Flow<Pair<Boolean, String>> = callbackFlow {
        trySend(_urgentAlertFlow.value)
        var listener: ListenerRegistration? = null
        try {
            val docRef = firestore.document("$devicePath/comandos/alerta_urgente")
            listener = docRef.addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(_urgentAlertFlow.value)
                    return@addSnapshotListener
                }
                if (snapshot != null && snapshot.exists()) {
                    val activa = snapshot.getBoolean("activa") ?: false
                    val supervisor = snapshot.getString("supervisor") ?: ""
                    _urgentAlertFlow.value = Pair(activa, supervisor)
                    trySend(Pair(activa, supervisor))
                } else {
                    trySend(_urgentAlertFlow.value)
                }
            }
        } catch (e: Exception) {
            trySend(_urgentAlertFlow.value)
        }

        awaitClose {
            listener?.remove()
        }
    }

    // Actualizar umbral operativo y silencio del buzzer (el puente lo reenvía al gateway)
    suspend fun updateThresholdConfig(threshold: Int, buzzerSilenced: Boolean): Result<Boolean> {
        val safeThreshold = threshold.coerceIn(50, 100)
        _thresholdConfigFlow.value = Pair(safeThreshold, buzzerSilenced)
        return writeOrQueue {
            firestore.document("$devicePath/configuracion/parametros").set(
                mapOf(
                    "umbralLlenado" to safeThreshold,
                    "buzzerSilenciado" to buzzerSilenced,
                    "timestamp" to System.currentTimeMillis()
                )
            )
        }
    }

    // Escucha reactiva de los parámetros de configuración de sede
    fun observeThresholdConfig(): Flow<Pair<Int, Boolean>> = callbackFlow {
        trySend(_thresholdConfigFlow.value)
        var listener: ListenerRegistration? = null
        try {
            val docRef = firestore.document("$devicePath/configuracion/parametros")
            listener = docRef.addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(_thresholdConfigFlow.value)
                    return@addSnapshotListener
                }
                if (snapshot != null && snapshot.exists()) {
                    val umbral = snapshot.getLong("umbralLlenado")?.toInt() ?: 80
                    val silenciado = snapshot.getBoolean("buzzerSilenciado") ?: false
                    _thresholdConfigFlow.value = Pair(umbral, silenciado)
                    trySend(Pair(umbral, silenciado))
                } else {
                    trySend(_thresholdConfigFlow.value)
                }
            }
        } catch (e: Exception) {
            trySend(_thresholdConfigFlow.value)
        }

        awaitClose {
            listener?.remove()
        }
    }

    // OPERACIONES CRUD DE CONTENEDORES (FIRESTORE)

    // READ: Observar todos los contenedores en tiempo real desde Firestore
    fun observeBins(): Flow<List<WasteBin>> = callbackFlow {
        trySend(_binsFlow.value)
        var listener: ListenerRegistration? = null
        try {
            val colRef = firestore.collection("contenedores")
            listener = colRef.addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(_binsFlow.value)
                    return@addSnapshotListener
                }
                if (snapshot != null && !snapshot.isEmpty) {
                    val list = snapshot.documents.mapNotNull { doc ->
                        doc.toObject(WasteBin::class.java)?.copy(id = doc.id)
                    }
                    _binsFlow.value = list
                    trySend(list)
                } else if (snapshot != null && snapshot.isEmpty) {
                    // La colección quedó vacía (por ejemplo, se borró el último contenedor)
                    _localBins.clear()
                    _binsFlow.value = emptyList()
                    trySend(emptyList())
                }
            }
        } catch (e: Exception) {
            trySend(_binsFlow.value)
        }

        awaitClose {
            listener?.remove()
        }
    }

    // CREATE: Registrar nuevo contenedor en Firestore
    suspend fun addBin(bin: WasteBin): Result<Boolean> {
        val docRef = firestore.collection("contenedores").document()
        val newBin = bin.copy(id = docRef.id)
        return writeOrQueue { docRef.set(newBin) }.onSuccess {
            _localBins.add(newBin)
            _binsFlow.value = _localBins.toList()
        }
    }

    // UPDATE: Actualizar contenedor existente en Firestore
    suspend fun updateBin(bin: WasteBin): Result<Boolean> {
        return writeOrQueue { firestore.collection("contenedores").document(bin.id).set(bin) }.onSuccess {
            val index = _localBins.indexOfFirst { it.id == bin.id }
            if (index != -1) _localBins[index] = bin else _localBins.add(bin)
            _binsFlow.value = _localBins.toList()
        }
    }

    // DELETE: Eliminar contenedor de Firestore
    suspend fun deleteBin(binId: String): Result<Boolean> {
        return writeOrQueue { firestore.collection("contenedores").document(binId).delete() }.onSuccess {
            _localBins.removeAll { it.id == binId }
            _binsFlow.value = _localBins.toList()
        }
    }
}
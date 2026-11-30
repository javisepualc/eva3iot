package cl.inacap.smartwaste.data.model

data class TelemetryData(
    val llenadoPorcentaje: Int = 0,
    val distanciaCm: Double = 0.0,
    val temperatura: Double = 0.0,
    val humedad: Double = 0.0,
    val gasADC: Int = 0,
    val lineaBaseGas: Int = 0,
    val volcado: Boolean = false,
    val tapaAbierta: Boolean = false,
    val presenciaDetectada: Boolean = false,
    val modoLimpieza: Boolean = false,
    val timestamp: Long = 0L
) {
    fun sanitized(): TelemetryData = copy(
        llenadoPorcentaje = llenadoPorcentaje.coerceIn(0, 100),
        distanciaCm = if (distanciaCm.isFinite()) distanciaCm.coerceIn(0.0, 400.0) else 0.0,
        temperatura = if (temperatura.isFinite()) temperatura.coerceIn(-20.0, 80.0) else 0.0,
        humedad = if (humedad.isFinite()) humedad.coerceIn(0.0, 100.0) else 0.0,
        gasADC = gasADC.coerceIn(0, 4095),
        lineaBaseGas = lineaBaseGas.coerceIn(0, 4095)
    )

    val isHardwareConnected: Boolean
        get() {
            if (timestamp == 0L) return false
            val diffSeconds = (System.currentTimeMillis() - timestamp) / 1000
            return diffSeconds <= 6
        }

    val estadoContenido: String
        get() = when {
            !isHardwareConnected -> "En espera de telemetría"
            humedad > 75.0 && temperatura > 24.0 -> "En descomposición"
            humedad > 62.0 -> "Húmedo"
            else -> "Seco"
        }

    val estadoAire: String
        get() = when {
            !isHardwareConnected -> "En espera de telemetría"
            lineaBaseGas == 0 -> "Calibrando sensor..."
            gasADC > lineaBaseGas * 20.0 -> "Gas peligroso"
            gasADC > lineaBaseGas * 1.20 -> "Olores detectados"
            else -> "Aire limpio"
        }

    val recomendacion: Pair<String, String>
        get() = when {
            !isHardwareConnected -> Pair("En espera de enlace", "OFFLINE")
            volcado -> Pair("Contenedor volcado", "DANGER")
            llenadoPorcentaje > 85 || (lineaBaseGas > 0 && gasADC > lineaBaseGas * 20.0) -> Pair("Requiere vaciado", "DANGER")
            llenadoPorcentaje > 60 || (humedad > 75.0 && temperatura > 24.0) -> Pair("Vaciar pronto", "WARN")
            else -> Pair("Operación normal", "OK")
        }
}

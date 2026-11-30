package cl.inacap.smartwaste.util

import cl.inacap.smartwaste.BuildConfig

/**
 * Políticas de seguridad compartidas (ISO/IEC 27001 A.5.17 / A.8.5 - autenticación segura).
 */
object SecurityPolicy {

    /**
     * Clave de API compartida con el gateway ESP32 (cabecera X-API-Key).
     * Se inyecta en tiempo de compilación desde local.properties (no versionado en Git)
     * mediante BuildConfig, en lugar de quedar escrita en el código fuente.
     */
    val GATEWAY_API_KEY: String = BuildConfig.GATEWAY_API_KEY

    /** Devuelve null si la contraseña cumple la política, o el mensaje de error correspondiente. */
    fun validatePassword(pass: String): String? = when {
        pass.length < 8 -> "La contraseña debe tener al menos 8 caracteres"
        !pass.any { it.isUpperCase() } -> "La contraseña debe incluir al menos una letra mayúscula (A-Z)"
        !pass.any { it.isLowerCase() } -> "La contraseña debe incluir al menos una letra minúscula (a-z)"
        !pass.any { it.isDigit() } -> "La contraseña debe incluir al menos un número (0-9)"
        !pass.any { !it.isLetterOrDigit() } -> "La contraseña debe incluir al menos un símbolo especial (!@#$...)"
        else -> null
    }

    /** Limpia texto libre antes de enviarlo al microcontrolador (evita inyección en JSON/serial). */
    fun sanitizeDeviceText(text: String, maxLen: Int = 24): String =
        text.uppercase()
            .filter { it.isLetterOrDigit() || it == ' ' || it == '.' || it == '!' || it == '-' }
            .trim()
            .take(maxLen)
}
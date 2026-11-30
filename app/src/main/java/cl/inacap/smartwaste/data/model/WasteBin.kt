package cl.inacap.smartwaste.data.model

data class WasteBin(
    val id: String = "",
    val nombre: String = "",
    val ubicacion: String = "",
    val tipoResiduo: String = "Orgánico",
    val capacidadLitros: Int = 50,
    val umbralAlerta: Int = 80,
    val activo: Boolean = true,
    val fechaRegistro: Long = System.currentTimeMillis()
)
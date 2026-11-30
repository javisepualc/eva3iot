package cl.inacap.smartwaste.ui.screens.containers

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import cl.inacap.smartwaste.data.model.WasteBin
import cl.inacap.smartwaste.ui.theme.*
import cl.inacap.smartwaste.viewmodel.WasteBinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContainersScreen(
    navController: NavController,
    viewModel: WasteBinViewModel
) {
    val bins by viewModel.bins.collectAsState()
    val feedbackMessage by viewModel.feedbackMessage.collectAsState()

    var showDialog by remember { mutableStateOf(false) }
    var editingBin by remember { mutableStateOf<WasteBin?>(null) }
    var binToDelete by remember { mutableStateOf<WasteBin?>(null) }

    // Campos del formulario
    var formNombre by remember { mutableStateOf("") }
    var formUbicacion by remember { mutableStateOf("") }
    var formTipo by remember { mutableStateOf("Orgánico") }
    var formCapacidad by remember { mutableStateOf("50") }
    var formUmbral by remember { mutableStateOf("80") }

    val tiposResiduo = listOf("Orgánico", "Reciclable", "General", "Peligroso")

    fun openCreateDialog() {
        editingBin = null
        formNombre = ""
        formUbicacion = ""
        formTipo = "Orgánico"
        formCapacidad = "50"
        formUmbral = "80"
        showDialog = true
    }

    fun openEditDialog(bin: WasteBin) {
        editingBin = bin
        formNombre = bin.nombre
        formUbicacion = bin.ubicacion
        formTipo = bin.tipoResiduo
        formCapacidad = bin.capacidadLitros.toString()
        formUmbral = bin.umbralAlerta.toString()
        showDialog = true
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Gestión de Contenedores",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp,
                            color = SlateTextPrimary
                        )
                        Text(
                            text = "CRUD en Cloud Firestore (${bins.size} activos)",
                            fontSize = 11.sp,
                            color = SlateTextSecondary
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver",
                            tint = SlateTextPrimary
                        )
                    }
                },
                actions = {
                    FilledTonalButton(
                        onClick = { openCreateDialog() },
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = PastelMintLight,
                            contentColor = PastelMintDark
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Nuevo", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = PastelCanvas)
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { openCreateDialog() },
                containerColor = PastelMintPrimary,
                contentColor = Color.White,
                shape = CircleShape
            ) {
                Icon(Icons.Default.Add, contentDescription = "Agregar Contenedor")
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(PastelCanvas)
                .padding(paddingValues)
        ) {
            if (bins.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text("🗑️", fontSize = 48.sp)
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "No hay contenedores registrados",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = SlateTextPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Pulsa el botón \"+ Nuevo\" para agregar un punto limpio o basurero inteligente a Cloud Firestore.",
                        color = SlateTextSecondary,
                        fontSize = 13.sp,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = PastelSkyLight.copy(alpha = 0.5f),
                            border = BorderStroke(1.dp, PastelSkyBorder.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("☁️", fontSize = 20.sp)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Colección en Cloud Firestore: /contenedores",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = PastelSkyDark
                                    )
                                    Text(
                                        text = "Cualquier alta, edición o baja se sincroniza en tiempo real.",
                                        fontSize = 11.sp,
                                        color = SlateTextSecondary
                                    )
                                }
                            }
                        }
                    }

                    items(bins, key = { it.id }) { bin ->
                        BinCard(
                            bin = bin,
                            onEdit = { openEditDialog(bin) },
                            onDelete = { binToDelete = bin }
                        )
                    }

                    item {
                        Spacer(modifier = Modifier.height(72.dp))
                    }
                }
            }
        }
    }

    // DIÁLOGO DE CREACIÓN / EDICIÓN (CREATE & UPDATE)
    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = {
                Text(
                    text = if (editingBin == null) "Nuevo Contenedor IoT" else "Editar Contenedor",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                    color = SlateTextPrimary
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = formNombre,
                        onValueChange = { formNombre = it },
                        label = { Text("Nombre o Código") },
                        placeholder = { Text("Ej: Contenedor Hall Central") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    OutlinedTextField(
                        value = formUbicacion,
                        onValueChange = { formUbicacion = it },
                        label = { Text("Ubicación Física") },
                        placeholder = { Text("Ej: Pabellón A • Piso 1") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Text(
                        text = "Tipo de Residuo:",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SlateTextSecondary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        tiposResiduo.take(2).forEach { tipo ->
                            FilterChip(
                                selected = formTipo == tipo,
                                onClick = { formTipo = tipo },
                                label = { Text(tipo, fontSize = 11.sp) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        tiposResiduo.drop(2).forEach { tipo ->
                            FilterChip(
                                selected = formTipo == tipo,
                                onClick = { formTipo = tipo },
                                label = { Text(tipo, fontSize = 11.sp) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = formCapacidad,
                            onValueChange = { if (it.all { c -> c.isDigit() }) formCapacidad = it },
                            label = { Text("Capacidad (L)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        )

                        OutlinedTextField(
                            value = formUmbral,
                            onValueChange = { if (it.all { c -> c.isDigit() }) formUmbral = it },
                            label = { Text("Umbral (%)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val cap = formCapacidad.toIntOrNull() ?: 50
                        val umb = formUmbral.toIntOrNull() ?: 80
                        if (editingBin == null) {
                            viewModel.addBin(
                                nombre = formNombre.ifBlank { "Contenedor Nuevo" },
                                ubicacion = formUbicacion.ifBlank { "Edificio Sede" },
                                tipoResiduo = formTipo,
                                capacidad = cap,
                                umbral = umb
                            )
                        } else {
                            viewModel.updateBin(
                                id = editingBin!!.id,
                                nombre = formNombre.ifBlank { editingBin!!.nombre },
                                ubicacion = formUbicacion.ifBlank { editingBin!!.ubicacion },
                                tipoResiduo = formTipo,
                                capacidad = cap,
                                umbral = umb
                            )
                        }
                        showDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PastelMintPrimary),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(if (editingBin == null) "Guardar en Firestore" else "Actualizar", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) {
                    Text("Cancelar", color = SlateTextSecondary)
                }
            }
        )
    }

    // DIÁLOGO DE CONFIRMACIÓN DE ELIMINACIÓN (DELETE)
    if (binToDelete != null) {
        AlertDialog(
            onDismissRequest = { binToDelete = null },
            icon = { Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = PastelRoseDark) },
            title = { Text("¿Eliminar Contenedor?", fontWeight = FontWeight.Bold) },
            text = {
                Text("Se eliminará permanentemente \"${binToDelete?.nombre}\" de Cloud Firestore.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        binToDelete?.let { viewModel.deleteBin(it.id) }
                        binToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PastelRosePrimary),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Eliminar", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { binToDelete = null }) {
                    Text("Cancelar", color = SlateTextSecondary)
                }
            }
        )
    }
}

@Composable
private fun BinCard(
    bin: WasteBin,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val (tipoColor, tipoBg) = when (bin.tipoResiduo) {
        "Orgánico" -> Pair(PastelMintDark, PastelMintLight)
        "Reciclable" -> Pair(PastelSkyDark, PastelSkyLight)
        "Peligroso" -> Pair(PastelRoseDark, PastelRoseLight)
        else -> Pair(PastelLavenderDark, PastelLavenderLight)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = PastelSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        border = BorderStroke(1.dp, PastelWellBorder.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = tipoBg,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = when (bin.tipoResiduo) {
                                "Orgánico" -> "🌱"
                                "Reciclable" -> "♻️"
                                "Peligroso" -> "⚠️"
                                else -> "🗑️"
                            },
                            fontSize = 20.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = bin.nombre,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = SlateTextPrimary
                    )
                    Text(
                        text = "📍 ${bin.ubicacion}",
                        fontSize = 12.sp,
                        color = SlateTextSecondary
                    )
                }

                // Acciones de edición y borrado
                IconButton(onClick = onEdit, modifier = Modifier.size(34.dp)) {
                    Icon(
                        Icons.Default.Edit,
                        contentDescription = "Editar",
                        tint = PastelSkyDark,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "Eliminar",
                        tint = PastelRoseDark,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = PastelWellBorder.copy(alpha = 0.3f))
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = tipoBg,
                    border = BorderStroke(0.8.dp, tipoColor.copy(alpha = 0.3f))
                ) {
                    Text(
                        text = bin.tipoResiduo,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = tipoColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                Text(
                    text = "Capacidad: ${bin.capacidadLitros} L",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = SlateTextSecondary
                )

                Text(
                    text = "Alerta: > ${bin.umbralAlerta}%",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (bin.umbralAlerta > 80) PastelRoseDark else PastelMintDark
                )
            }
        }
    }
}
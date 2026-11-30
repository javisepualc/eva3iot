package cl.inacap.smartwaste.ui.screens.actuators

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import cl.inacap.smartwaste.ui.theme.*
import cl.inacap.smartwaste.viewmodel.WasteBinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActuatorsScreen(
    navController: NavController,
    viewModel: WasteBinViewModel
) {
    val telemetry by viewModel.telemetry.collectAsState()
    val isSending by viewModel.isSendingCommand.collectAsState()
    val alertaUrgente by viewModel.alertaUrgente.collectAsState()
    val alertaSupervisor by viewModel.alertaSupervisor.collectAsState()
    var irEnabled by remember { mutableStateOf(true) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Control de Dispositivos", fontWeight = FontWeight.Bold, color = SlateTextPrimary) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = SlateTextPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = PastelCanvas)
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(PastelCanvas)
                .padding(paddingValues)
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (alertaUrgente) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = PastelRoseLight)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.PriorityHigh, contentDescription = null, tint = PastelRoseDark)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Orden de Vaciado Urgente", fontWeight = FontWeight.Bold, color = PastelRoseDark, fontSize = 13.sp)
                            if (alertaSupervisor.isNotBlank()) {
                                Text("Emitida por: $alertaSupervisor", fontSize = 11.sp, color = SlateTextSecondary)
                            }
                        }
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (telemetry.modoLimpieza) PastelSkyLight else Color.White
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.CleaningServices,
                            contentDescription = null,
                            tint = if (telemetry.modoLimpieza) PastelSkyDark else PastelMintDark,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Modo Limpieza (Tapa Fija)", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = SlateTextPrimary)
                            Text(
                                text = if (telemetry.modoLimpieza) "Tapa abierta a 90° (Activo)" else "Tapa en reposo (Inactivo)",
                                fontSize = 11.sp,
                                color = if (telemetry.modoLimpieza) PastelSkyDark else SlateTextSecondary,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = if (telemetry.modoLimpieza)
                            "La tapa permanecerá fija para cambiar la bolsa o limpiar el basurero. Presione 'Cerrar Tapa' al terminar."
                        else
                            "Permite mantener la tapa abierta sin que se cierre automáticamente mientras se cambia la bolsa.",
                        fontSize = 13.sp,
                        color = SlateTextSecondary,
                        lineHeight = 18.sp
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { viewModel.toggleCleaningMode(true) },
                            modifier = Modifier.weight(1f).height(46.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PastelSkyPrimary),
                            enabled = !isSending && !telemetry.modoLimpieza
                        ) {
                            Text("Abrir Limpieza", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }

                        Button(
                            onClick = { viewModel.toggleCleaningMode(false) },
                            modifier = Modifier.weight(1f).height(46.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PastelMintPrimary),
                            enabled = !isSending && telemetry.modoLimpieza
                        ) {
                            Text("Cerrar Tapa", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Delete, contentDescription = null, tint = PastelMintPrimary, modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Apertura Normal", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = SlateTextPrimary)
                            Text("Servomotores de la tapa", fontSize = 11.sp, color = SlateTextSecondary)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "Abre la tapa durante 4 segundos para arrojar basura y la cierra suavemente.",
                        fontSize = 13.sp,
                        color = SlateTextSecondary
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = { viewModel.triggerLidOpening(4.0) },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PastelMintPrimary),
                        enabled = !isSending && !telemetry.modoLimpieza
                    ) {
                        Text(
                            text = if (isSending) "Enviando comando..."
                                   else if (telemetry.modoLimpieza) "Bloqueado por Limpieza"
                                   else "Abrir Tapa (4s)",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = PastelPeachPrimary, modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Alarma Sonora", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = SlateTextPrimary)
                            Text("Zumbador del basurero y gateway", fontSize = 11.sp, color = SlateTextSecondary)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "Emite un pitido de prueba para verificar el altavoz y la conexión inalámbrica.",
                        fontSize = 13.sp,
                        color = SlateTextSecondary
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = { viewModel.testBuzzer() },
                        modifier = Modifier.fillMaxWidth().height(46.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PastelPeachPrimary),
                        enabled = !isSending && !telemetry.modoLimpieza
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Probar Pitido", fontWeight = FontWeight.Bold)
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Sensors, contentDescription = null, tint = PastelLavenderPrimary, modifier = Modifier.size(22.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Sensor Infrarrojo", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = SlateTextPrimary)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Abre la tapa automáticamente al acercar la mano al sensor frontal.",
                            fontSize = 12.sp,
                            color = SlateTextSecondary
                        )
                    }

                    Switch(
                        checked = irEnabled,
                        onCheckedChange = {
                            irEnabled = it
                            viewModel.toggleProximitySensor(it)
                        },
                        enabled = !telemetry.modoLimpieza,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = PastelLavenderPrimary,
                            checkedTrackColor = PastelLavenderLight
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

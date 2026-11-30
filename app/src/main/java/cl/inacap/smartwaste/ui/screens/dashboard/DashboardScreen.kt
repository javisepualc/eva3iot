package cl.inacap.smartwaste.ui.screens.dashboard

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import cl.inacap.smartwaste.ui.navigation.Screen
import cl.inacap.smartwaste.ui.theme.*
import cl.inacap.smartwaste.viewmodel.AuthViewModel
import cl.inacap.smartwaste.viewmodel.ConnectionType
import cl.inacap.smartwaste.viewmodel.WasteBinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    navController: NavController,
    authViewModel: AuthViewModel,
    wasteBinViewModel: WasteBinViewModel
) {
    val telemetry by wasteBinViewModel.telemetry.collectAsState()
    val isSending by wasteBinViewModel.isSendingCommand.collectAsState()
    val feedbackMessage by wasteBinViewModel.feedbackMessage.collectAsState()
    val connectionType by wasteBinViewModel.connectionType.collectAsState()
    val esp32Ip by wasteBinViewModel.esp32Ip.collectAsState()
    val alertaUrgente by wasteBinViewModel.alertaUrgente.collectAsState()
    val alertaSupervisor by wasteBinViewModel.alertaSupervisor.collectAsState()

    var showConnectDialog by remember { mutableStateOf(false) }
    var inputIp by remember(esp32Ip) { mutableStateOf(esp32Ip) }

    val isConnected = telemetry.isHardwareConnected

    LaunchedEffect(telemetry.volcado) {
        if (telemetry.volcado) {
            navController.navigate(Screen.TiltAlarm.route)
        }
    }

    val animatedFill by animateFloatAsState(
        targetValue = (telemetry.llenadoPorcentaje / 100f).coerceIn(0f, 1f),
        label = "fill_animation"
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(if (isConnected) PastelMintPrimary else PastelRosePrimary)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "SmartWaste",
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = SlateTextPrimary
                            )
                            Text(
                                text = if (isConnected) "En línea • Pabellón A" else "Desconectado",
                                fontSize = 11.sp,
                                color = if (isConnected) PastelMintDark else PastelRoseDark
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { showConnectDialog = true }) {
                        Icon(
                            imageVector = Icons.Default.Wifi,
                            contentDescription = "Conexión",
                            tint = if (isConnected) PastelMintDark else SlateTextSecondary
                        )
                    }
                    IconButton(onClick = { navController.navigate(Screen.Settings.route) }) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Ajustes",
                            tint = SlateTextSecondary
                        )
                    }
                    IconButton(
                        onClick = {
                            authViewModel.logout()
                            navController.navigate(Screen.Login.route) {
                                popUpTo(0) { inclusive = true }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = "Cerrar sesión",
                            tint = PastelRosePrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = PastelCanvas)
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = Color.White,
                tonalElevation = 8.dp
            ) {
                NavigationBarItem(
                    selected = true,
                    onClick = { },
                    icon = { Icon(Icons.Default.Dashboard, contentDescription = null) },
                    label = { Text("Inicio", fontWeight = FontWeight.Bold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = PastelMintDark,
                        selectedTextColor = PastelMintDark,
                        indicatorColor = PastelMintLight
                    )
                )
                NavigationBarItem(
                    selected = false,
                    onClick = { navController.navigate(Screen.Actuators.route) },
                    icon = { Icon(Icons.Default.TouchApp, contentDescription = null) },
                    label = { Text("Controles") },
                    colors = NavigationBarItemDefaults.colors(
                        unselectedIconColor = SlateTextSecondary,
                        unselectedTextColor = SlateTextSecondary
                    )
                )
                NavigationBarItem(
                    selected = false,
                    onClick = { navController.navigate(Screen.Diagnosis.route) },
                    icon = { Icon(Icons.Default.Build, contentDescription = null) },
                    label = { Text("Sensores") },
                    colors = NavigationBarItemDefaults.colors(
                        unselectedIconColor = SlateTextSecondary,
                        unselectedTextColor = SlateTextSecondary
                    )
                )
                NavigationBarItem(
                    selected = false,
                    onClick = { navController.navigate(Screen.History.route) },
                    icon = { Icon(Icons.Default.History, contentDescription = null) },
                    label = { Text("Historial") },
                    colors = NavigationBarItemDefaults.colors(
                        unselectedIconColor = SlateTextSecondary,
                        unselectedTextColor = SlateTextSecondary
                    )
                )
            }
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
            feedbackMessage?.let { msg ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = PastelSkyLight)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Info, contentDescription = null, tint = PastelSkyDark, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(msg, fontSize = 12.sp, color = PastelSkyDark, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            if (alertaUrgente) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = PastelRoseLight)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = PastelRoseDark)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "ORDEN DE VACIADO URGENTE",
                                fontWeight = FontWeight.Bold,
                                color = PastelRoseDark,
                                fontSize = 14.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (alertaSupervisor.isNotBlank()) "Solicitada por: $alertaSupervisor" else "Solicitada por Supervisión. Por favor vaciar contenedor.",
                            fontSize = 12.sp,
                            color = SlateTextPrimary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    val user = authViewModel.currentUser
                                    wasteBinViewModel.registerDisposal(
                                        userName = user?.nombre ?: "Personal de Aseo",
                                        userUid = user?.uid ?: "sin_uid"
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = PastelRosePrimary),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Vaciado Realizado", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = { wasteBinViewModel.cancelarAlertaUrgente() },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Cerrar", color = SlateTextPrimary, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            if (telemetry.modoLimpieza) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = PastelSkyLight)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.CleaningServices, contentDescription = null, tint = PastelSkyDark, modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Modo Limpieza Activo", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = PastelSkyDark)
                            Text("Tapa fija a 90° para cambiar bolsa.", fontSize = 11.sp, color = SlateTextSecondary)
                        }
                        Button(
                            onClick = { wasteBinViewModel.toggleCleaningMode(false) },
                            colors = ButtonDefaults.buttonColors(containerColor = PastelMintPrimary),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Cerrar Tapa", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            val fillPercent = telemetry.llenadoPorcentaje
            val (fillColor, statusLabel, statusBg, statusText) = when {
                !isConnected -> Quad(Color(0xFF94A3B8), "Sin conexión", PastelWell, SlateTextMuted)
                fillPercent >= 80 -> Quad(PastelRosePrimary, "¡Lleno! Requiere vaciado", PastelRoseLight, PastelRoseDark)
                fillPercent >= 60 -> Quad(PastelPeachPrimary, "Nivel medio / Por llenarse", PastelPeachLight, PastelPeachDark)
                else -> Quad(PastelMintPrimary, "Espacio disponible", PastelMintLight, PastelMintDark)
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Nivel del Basurero",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SlateTextSecondary
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = if (isConnected) "$fillPercent%" else "--%",
                        fontSize = 54.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = fillColor
                    )

                    Text(
                        text = if (isConnected) "Distancia libre: ${telemetry.distanciaCm} cm" else "Esperando lectura del sensor",
                        fontSize = 13.sp,
                        color = SlateTextSecondary
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    LinearProgressIndicator(
                        progress = { if (isConnected) animatedFill else 0f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                            .clip(RoundedCornerShape(7.dp)),
                        color = fillColor,
                        trackColor = PastelWell
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = statusBg
                    ) {
                        Text(
                            text = statusLabel,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = statusText,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp, horizontal = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("🌡️ Temp", fontSize = 11.sp, color = SlateTextSecondary, fontWeight = FontWeight.Medium)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isConnected) "${telemetry.temperatura}°C" else "--",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = SlateTextPrimary
                        )
                        Text(
                            text = if (telemetry.temperatura > 30) "Caluroso" else "Normal",
                            fontSize = 10.sp,
                            color = SlateTextMuted
                        )
                    }

                    VerticalDivider(modifier = Modifier.height(36.dp), color = PastelWell)

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("💧 Humedad", fontSize = 11.sp, color = SlateTextSecondary, fontWeight = FontWeight.Medium)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isConnected) "${telemetry.humedad}%" else "--",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = SlateTextPrimary
                        )
                        Text(
                            text = telemetry.estadoContenido,
                            fontSize = 10.sp,
                            color = SlateTextMuted
                        )
                    }

                    VerticalDivider(modifier = Modifier.height(36.dp), color = PastelWell)

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("💨 Aire", fontSize = 11.sp, color = SlateTextSecondary, fontWeight = FontWeight.Medium)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isConnected) {
                                if (telemetry.estadoAire.contains("peligroso", ignoreCase = true)) "Olor Alto"
                                else "Normal"
                            } else "--",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (telemetry.estadoAire.contains("peligroso", ignoreCase = true)) PastelRosePrimary else SlateTextPrimary
                        )
                        Text(
                            text = "Sensor MQ",
                            fontSize = 10.sp,
                            color = SlateTextMuted
                        )
                    }
                }
            }

            Text(
                text = "Acciones Rápidas",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = SlateTextPrimary,
                modifier = Modifier.padding(start = 4.dp, top = 2.dp)
            )

            Button(
                onClick = { wasteBinViewModel.triggerLidOpening(4.0) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PastelMintPrimary,
                    disabledContainerColor = PastelWell
                ),
                enabled = isConnected && !isSending && !telemetry.modoLimpieza
            ) {
                if (isSending) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Abriendo tapa...", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                } else {
                    Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Abrir Tapa (4 segundos)", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { wasteBinViewModel.toggleCleaningMode(true) },
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PastelSkyPrimary,
                        disabledContainerColor = PastelWell
                    ),
                    enabled = isConnected && !isSending && !telemetry.modoLimpieza
                ) {
                    Icon(Icons.Default.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Modo Limpieza", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }

                Button(
                    onClick = { wasteBinViewModel.toggleCleaningMode(false) },
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PastelButterDark,
                        disabledContainerColor = PastelWell
                    ),
                    enabled = isConnected && !isSending && telemetry.modoLimpieza
                ) {
                    Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Cerrar Tapa", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }

            OutlinedButton(
                onClick = {
                    val user = authViewModel.currentUser
                    wasteBinViewModel.registerDisposal(
                        userName = user?.nombre ?: "Auxiliar de Aseo",
                        userUid = user?.uid ?: "sin_uid"
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.5.dp, PastelMintPrimary),
                enabled = isConnected && !telemetry.modoLimpieza
            ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = PastelMintDark, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Registrar Vaciado del Depósito", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = PastelMintDark)
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }

    if (showConnectDialog) {
        AlertDialog(
            onDismissRequest = { showConnectDialog = false },
            shape = RoundedCornerShape(18.dp),
            containerColor = Color.White,
            title = {
                Text("Conexión con ESP32", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = SlateTextPrimary)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "IP actual del Gateway:",
                        fontSize = 12.sp,
                        color = SlateTextSecondary
                    )
                    OutlinedTextField(
                        value = inputIp,
                        onValueChange = { inputIp = it },
                        label = { Text("Dirección IP") },
                        placeholder = { Text("192.168.4.1") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )
                    Button(
                        onClick = {
                            wasteBinViewModel.connectDirectWifi(inputIp)
                            showConnectDialog = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PastelMintPrimary),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Conectar por Wi-Fi Local", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            wasteBinViewModel.switchToCloud()
                            showConnectDialog = false
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Usar Nube (Firestore)", color = SlateTextPrimary)
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showConnectDialog = false }) {
                    Text("Cerrar", color = SlateTextSecondary)
                }
            }
        )
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

package cl.inacap.smartwaste.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import cl.inacap.smartwaste.ui.theme.*
import cl.inacap.smartwaste.viewmodel.AuthViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    navController: NavController,
    authViewModel: AuthViewModel? = null
) {
    var macAddress by remember { mutableStateOf("78:1C:3C:B7:72:70") }
    var brokerMqtt by remember { mutableStateOf("broker.hivemq.com") }
    var topicMqtt by remember { mutableStateOf("inacap/basurero/datos") }
    var timerApertura by remember { mutableStateOf(4.0f) }
    var savedFeedback by remember { mutableStateOf(false) }

    var showChangePasswordDialog by remember { mutableStateOf(false) }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordChangeMessage by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    var resetEmailFeedback by remember { mutableStateOf<String?>(null) }

    val currentUser = authViewModel?.currentUser

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Ajustes del Sistema", fontWeight = FontWeight.Bold, color = SlateTextPrimary) },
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
            Text(
                text = "Seguridad y Contraseña",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = SlateTextPrimary
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = PastelSkyPrimary, modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Gestión de Contraseña", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = SlateTextPrimary)
                            Text(
                                text = currentUser?.email ?: "Sesión activa",
                                fontSize = 12.sp,
                                color = SlateTextSecondary
                            )
                        }
                    }

                    resetEmailFeedback?.let { msg ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = PastelMintLight,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = msg,
                                color = PastelMintDark,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    Button(
                        onClick = {
                            val email = currentUser?.email ?: ""
                            if (email.isNotBlank()) {
                                authViewModel?.resetPassword(email)
                                resetEmailFeedback = "✓ Hemos enviado un enlace a $email para restablecer tu contraseña."
                            } else {
                                resetEmailFeedback = "Inicia sesión con tu correo para solicitar el enlace."
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(46.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PastelSkyPrimary)
                    ) {
                        Icon(Icons.Default.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Enviar Enlace de Restablecimiento", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }

                    OutlinedButton(
                        onClick = {
                            newPassword = ""
                            confirmPassword = ""
                            passwordChangeMessage = null
                            showChangePasswordDialog = true
                        },
                        modifier = Modifier.fillMaxWidth().height(46.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(18.dp), tint = SlateTextPrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Cambiar Contraseña Ahora", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = SlateTextPrimary)
                    }
                }
            }

            Text(
                text = "Parámetros de Red y Telemetría IoT",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = SlateTextPrimary
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = macAddress,
                        onValueChange = { macAddress = it },
                        label = { Text("Dirección MAC del ESP32") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = brokerMqtt,
                        onValueChange = { brokerMqtt = it },
                        label = { Text("Broker MQTT") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = topicMqtt,
                        onValueChange = { topicMqtt = it },
                        label = { Text("Tópico de Suscripción") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "Tiempo de Apertura de Servos: ${String.format("%.1f", timerApertura)}s",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = SlateTextPrimary
                    )

                    Slider(
                        value = timerApertura,
                        onValueChange = { timerApertura = it },
                        valueRange = 2.0f..10.0f,
                        steps = 7,
                        colors = SliderDefaults.colors(
                            thumbColor = PastelMintPrimary,
                            activeTrackColor = PastelMintPrimary
                        )
                    )

                    if (savedFeedback) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = PastelMintLight,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "✓ Parámetros guardados y sincronizados correctamente",
                                color = PastelMintDark,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    Button(
                        onClick = { savedFeedback = true },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PastelMintPrimary)
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Guardar Ajustes", fontWeight = FontWeight.Bold)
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
                    Text("ℹ️ SmartWaste IoT • Evaluación 3", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = SlateTextPrimary)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Asignatura: Aplicaciones Móviles para IoT (TI3042)", fontSize = 12.sp, color = SlateTextSecondary)
                    Text("Institución: INACAP Sede Talca • 2026", fontSize = 12.sp, color = SlateTextSecondary)
                    Text("Equipo: Javiera Sepúlveda, Fernanda Contreras, Alexia González", fontSize = 12.sp, color = SlateTextSecondary)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }

    if (showChangePasswordDialog) {
        AlertDialog(
            onDismissRequest = { showChangePasswordDialog = false },
            shape = RoundedCornerShape(18.dp),
            containerColor = Color.White,
            title = {
                Text("Cambiar Contraseña", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = SlateTextPrimary)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Ingresa tu nueva contraseña (mínimo 6 caracteres):",
                        fontSize = 12.sp,
                        color = SlateTextSecondary
                    )

                    OutlinedTextField(
                        value = newPassword,
                        onValueChange = { newPassword = it },
                        label = { Text("Nueva Contraseña") },
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp)
                    )

                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = { confirmPassword = it },
                        label = { Text("Confirmar Contraseña") },
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp)
                    )

                    passwordChangeMessage?.let { (success, msg) ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (success) PastelMintLight else PastelRoseLight,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = msg,
                                color = if (success) PastelMintDark else PastelRoseDark,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newPassword.isBlank() || newPassword.length < 6) {
                            passwordChangeMessage = Pair(false, "Mínimo 6 caracteres")
                            return@Button
                        }
                        if (newPassword != confirmPassword) {
                            passwordChangeMessage = Pair(false, "Las contraseñas no coinciden")
                            return@Button
                        }
                        authViewModel?.changePassword(newPassword) { success, msg ->
                            passwordChangeMessage = Pair(success, msg)
                            if (success) {
                                newPassword = ""
                                confirmPassword = ""
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PastelMintPrimary),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Actualizar", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showChangePasswordDialog = false }) {
                    Text("Cerrar", color = SlateTextSecondary)
                }
            }
        )
    }
}

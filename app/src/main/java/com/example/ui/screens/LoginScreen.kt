package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Email
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.viewmodel.InvoiceViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun GoogleLogo() {
    Canvas(modifier = Modifier.size(18.dp)) {
        val width = size.width
        val height = size.height
        val radius = width / 2f
        val innerRadius = radius * 0.55f
        
        // Google segment arcs
        // Red (Top Left/Center)
        drawArc(
            color = Color(0xFFEA4335),
            startAngle = 140f,
            sweepAngle = 100f,
            useCenter = true,
            size = Size(width, height)
        )
        // Yellow (Bottom Left)
        drawArc(
            color = Color(0xFFFBBC05),
            startAngle = 240f,
            sweepAngle = 45f,
            useCenter = true,
            size = Size(width, height)
        )
        // Green (Bottom right / Top right transition)
        drawArc(
            color = Color(0xFF34A853),
            startAngle = 285f,
            sweepAngle = 110f,
            useCenter = true,
            size = Size(width, height)
        )
        // Blue (Right / Bar element)
        drawArc(
            color = Color(0xFF4285F4),
            startAngle = 35f,
            sweepAngle = 105f,
            useCenter = true,
            size = Size(width, height)
        )
        
        // Inner negative space circle to form donut
        drawCircle(
            color = Color.White,
            radius = innerRadius,
            center = center
        )
        
        // Draw the horizontal bar of 'G' in blue
        val barHeight = height * 0.2f
        drawRect(
            color = Color(0xFF4285F4),
            topLeft = Offset(width * 0.45f, height * 0.4f),
            size = Size(width * 0.55f, barHeight)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(
    viewModel: InvoiceViewModel,
    modifier: Modifier = Modifier
) {
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    // Dialog sheets states
    var showGooglePicker by remember { mutableStateOf(false) }
    var showMobileSignup by remember { mutableStateOf(false) }
    
    // Mobile sign-up interactive states
    var selectMobileNo by remember { mutableStateOf("") }
    var inputOtp by remember { mutableStateOf("") }
    var otpSent by remember { mutableStateOf(false) }
    var otpTimer by remember { mutableStateOf(30) }
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    // Background timer for OTP resend simulation
    LaunchedEffect(otpSent) {
        if (otpSent) {
            otpTimer = 30
            while (otpTimer > 0) {
                delay(1000L)
                otpTimer--
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Visual Logo Header
            Card(
                modifier = Modifier
                    .size(96.dp)
                    .testTag("login_logo_card"),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.invoice_logo),
                        contentDescription = "Billing Desk Logo icon",
                        modifier = Modifier.size(76.dp),
                        contentScale = ContentScale.Fit
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Text Header
            Text(
                text = "Billing Desk",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Black,
                color = Color(0xFF1C1B1F)
            )
            
            Text(
                text = "Enter your credential details to securely manage professional invoices.",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.Gray,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )

            Spacer(modifier = Modifier.height(28.dp))

            // Username input
            OutlinedTextField(
                value = username,
                onValueChange = { username = it },
                label = { Text("Username") },
                placeholder = { Text("e.g. admin, partner1") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = "User Icon",
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("username_input_field"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = Color.LightGray
                )
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Password input
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Password (Optional)") },
                placeholder = { Text("admin123 or blank") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Lock Icon",
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                trailingIcon = {
                    val image = if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff
                    val description = if (passwordVisible) "Hide password" else "Show password"
                    
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(imageVector = image, contentDescription = description)
                    }
                },
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("password_input_field"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = Color.LightGray
                )
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Action: Login button
            Button(
                onClick = {
                    val userPayload = if (username.isBlank()) "Default Admin" else username
                    viewModel.attemptLogin(userPayload, password)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("login_submit_button"),
                shape = RoundedCornerShape(50.dp)
            ) {
                Text(
                    text = "Sign In",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Beautiful Divider with option headings
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HorizontalDivider(modifier = Modifier.weight(1f), color = Color.LightGray.copy(alpha = 0.5f))
                Text(
                    text = "OR CONTINUE WITH",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.Gray,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 14.dp)
                )
                HorizontalDivider(modifier = Modifier.weight(1f), color = Color.LightGray.copy(alpha = 0.5f))
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Clean modern 3rd-party row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Google Sign Up Option
                OutlinedButton(
                    onClick = { showGooglePicker = true },
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("google_signup_option"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        GoogleLogo()
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Google",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1E293B)
                        )
                    }
                }

                // Mobile OTP Sign Up Option
                OutlinedButton(
                    onClick = {
                        showMobileSignup = true
                        otpSent = false
                        selectMobileNo = ""
                        inputOtp = ""
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("mobile_signup_option"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Phone,
                            contentDescription = "Standard Phone Icon",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Phone OTP",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1E293B)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Action: Continue as Guest
            OutlinedButton(
                onClick = { viewModel.loginAsGuest() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("login_guest_button"),
                shape = RoundedCornerShape(50.dp)
            ) {
                Text(
                    text = "Skip to Guest Mode",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            HorizontalDivider(color = Color.LightGray.copy(alpha = 0.4f), modifier = Modifier.fillMaxWidth(0.5f))
            Spacer(modifier = Modifier.height(16.dp))
            
            Text(
                text = "Demo authorization: Key in any name or choose OAuth/SMS simulations.\nLocal secure storage, Pakistani Rupee ready.",
                style = MaterialTheme.typography.labelSmall,
                color = Color.LightGray,
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Light
            )
        }

        // Standard SnackHost for SMS alert dialogs
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 20.dp)
        )

        // ----------------------------------------------------
        // GOOGLE ACCOUNT PICKER SIMULATION DIALOG
        // ----------------------------------------------------
        if (showGooglePicker) {
            AlertDialog(
                onDismissRequest = { showGooglePicker = false },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        GoogleLogo()
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Choose Google Account",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                },
                text = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Select a linked Google Account profile to sign up on Billing Desk.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.Gray,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        
                        // User Account 1 (Corresponds to their context!)
                        Card(
                            onClick = {
                                viewModel.attemptLogin("Hanif Azad", "google-oauth")
                                showGooglePicker = false
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC)),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0))
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Email,
                                    contentDescription = "Standard Person icon",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Hanif Azad",
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF1E293B)
                                    )
                                    Text(
                                        text = "hanifazad23@gmail.com",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.Gray
                                    )
                                }
                            }
                        }

                        // Guest business account
                        Card(
                            onClick = {
                                viewModel.attemptLogin("Guest Partner", "google-oauth")
                                showGooglePicker = false
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC)),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0))
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Email,
                                    contentDescription = "Standard Person icon",
                                    tint = Color.Gray,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Billing Professional",
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF1E293B)
                                    )
                                    Text(
                                        text = "business@billingdesk.org",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.Gray
                                    )
                                }
                            }
                        }
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(onClick = { showGooglePicker = false }) {
                        Text("Cancel")
                    }
                },
                shape = RoundedCornerShape(24.dp)
            )
        }

        // ----------------------------------------------------
        // MOBILE PHONE OTP SIGN UP DIALOG
        // ----------------------------------------------------
        if (showMobileSignup) {
            AlertDialog(
                onDismissRequest = { showMobileSignup = false },
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Smartphone,
                            contentDescription = "Standard Smartphone icon",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = if (otpSent) "Verify OTP Code" else "Mobile Sign Up",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                },
                text = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (!otpSent) {
                            Text(
                                text = "Create or access your professional account using a verified Pakistani mobile number.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.Gray
                            )

                            // Country dial-prefix simulator + Phone Input
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFFF1F5F9))
                                        .padding(horizontal = 14.dp, vertical = 16.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "🇵🇰 +92",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF334155)
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = selectMobileNo,
                                    onValueChange = { input -> 
                                        if (input.all { it.isDigit() } && input.length <= 10) {
                                            selectMobileNo = input
                                        } 
                                    },
                                    placeholder = { Text("e.g. 3001234567") },
                                    label = { Text("Phone Number") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("mobile_signup_phone_field"),
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.Phone,
                                            contentDescription = "Phone design visual element",
                                            tint = Color.Gray,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                )
                            }
                            
                            Text(
                                text = "We'll send a virtual 4-digit OTP to your SMS carrier.",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.LightGray,
                                fontWeight = FontWeight.Normal
                            )
                        } else {
                            Text(
                                text = "Verification code compiled! A virtual SMS containing code [7860] was transmitted to +92 $selectMobileNo.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.DarkGray
                            )

                            OutlinedTextField(
                                value = inputOtp,
                                onValueChange = { input ->
                                    if (input.all { it.isDigit() } && input.length <= 4) {
                                        inputOtp = input
                                    }
                                },
                                placeholder = { Text("Enter 4-digit code") },
                                label = { Text("SMS Verification Code") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("mobile_signup_otp_field"),
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Lock,
                                        contentDescription = "OTP visual elements key",
                                        tint = Color.Gray,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = {
                                        otpSent = false
                                        inputOtp = ""
                                    }
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.ArrowBack, contentDescription = "Edit phone number icon")
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Change Number", style = MaterialTheme.typography.labelMedium)
                                    }
                                }

                                if (otpTimer > 0) {
                                    Text(
                                        text = "Resend in ${otpTimer}s",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.Gray
                                    )
                                } else {
                                    TextButton(
                                        onClick = {
                                            scope.launch {
                                                otpSent = true
                                                otpTimer = 30
                                                snackbarHostState.showSnackbar("New simulation OTP message sent: [7860]")
                                            }
                                        }
                                    ) {
                                        Text("Resend OTP")
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    if (!otpSent) {
                        Button(
                            onClick = {
                                if (selectMobileNo.length < 9) {
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Invalid length. Please key in a complete mobile number.")
                                    }
                                } else {
                                    otpSent = true
                                    inputOtp = ""
                                    scope.launch {
                                        snackbarHostState.showSnackbar("SMS simulator: Transmitting OTP [7860] to +92 $selectMobileNo.")
                                    }
                                }
                            },
                            shape = RoundedCornerShape(50.dp)
                        ) {
                            Text("Send OTP Link")
                        }
                    } else {
                        Button(
                            onClick = {
                                if (inputOtp == "7860" || inputOtp == "1234") {
                                    viewModel.attemptLogin("+92 $selectMobileNo Phone", "mobile-sms-verified")
                                    showMobileSignup = false
                                } else {
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Incorrect OTP. Prompt code is 7860 for authentication.")
                                    }
                                }
                            },
                            shape = RoundedCornerShape(50.dp)
                        ) {
                            Text("Confirm Sign In")
                        }
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showMobileSignup = false }) {
                        Text("Cancel")
                    }
                },
                shape = RoundedCornerShape(24.dp)
            )
        }
    }
}

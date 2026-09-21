package com.homeflix.tv.presentation.screens.auth

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.tv.material3.Text
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Button

@Composable
fun DeviceFlowScreen(
    onAuthenticated: () -> Unit,
    viewModel: DeviceFlowViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(Unit) {
        if (uiState is DeviceFlowState.Initial) {
            viewModel.startDeviceFlow()
        }
    }

    LaunchedEffect(uiState) {
        if (uiState is DeviceFlowState.Authenticated) {
            onAuthenticated()
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        when (val state = uiState) {
            is DeviceFlowState.Initial, is DeviceFlowState.Loading -> {
                Text(
                    text = "Connecting to Secure Server...",
                    style = MaterialTheme.typography.headlineMedium
                )
            }
            is DeviceFlowState.CodeReceived -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "Login to Continue",
                        style = MaterialTheme.typography.displaySmall
                    )
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    Text(
                        text = "1. Open your phone or computer and go to:",
                        style = MaterialTheme.typography.titleLarge
                    )
                    
                    Text(
                        text = state.verificationUri,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    Text(
                        text = "2. Enter this code:",
                        style = MaterialTheme.typography.titleLarge
                    )
                    
                    Text(
                        text = state.userCode,
                        style = MaterialTheme.typography.displayLarge,
                        fontWeight = FontWeight.ExtraBold,

//                        letterSpacing = 8.dp
                    )
                    
                    Spacer(modifier = Modifier.height(32.dp))
                    
                    Text(
                        text = "This screen will automatically update when you login.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                    )
                }
            }
            is DeviceFlowState.Error -> {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Authentication Error",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(onClick = { viewModel.startDeviceFlow() }) {
                        Text(text = "Try Again")
                    }
                }
            }
            else -> {
                // Handled by LaunchedEffect (Authenticated)
            }
        }
    }
}

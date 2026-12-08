package com.example.project.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.project.viewModel.AccountViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminScreen(
    accountViewModel: AccountViewModel,
    onBackToHomeClick: () -> Unit,
    onLogoutClick: () -> Unit
) {
    val currentAccount by accountViewModel.account.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Admin Dashboard") },
                actions = {
                    IconButton(onClick = {
                        accountViewModel.logout()
                        onLogoutClick()
                    }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = "Log out"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Hello, ${currentAccount?.fullName ?: "Admin"}!",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
            if (!currentAccount?.email.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = currentAccount?.email.orEmpty(),
                    color = Color.Gray,
                    fontSize = 14.sp
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "You are on the system administration page.",
                color = Color.Gray
            )
            Spacer(modifier = Modifier.height(24.dp))
            OutlinedButton(onClick = onBackToHomeClick) {
                Text("Go to Store Home")
            }
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = {
                    accountViewModel.logout()
                    onLogoutClick()
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEE4D2D))
            ) {
                Text("Log out to Home")
            }
        }
    }
}

package com.example.project.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.project.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectTopAppBar(
    onBackButtonClick: () -> Unit,
    modifier: Modifier = Modifier,
    currentUserName: String? = null,
    isAdmin: Boolean = false,
    searchText: String = "",
    onSearchTextChange: (String) -> Unit = {},
    onLoginClick: () -> Unit = {},
    onLogoutClick: () -> Unit = {},
    onAdminClick: () -> Unit = {}
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold
                )

                if (currentUserName == null) {
                    TextButton(onClick = onLoginClick) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = "Log in",
                            tint = Color(0xFFEE4D2D)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Log in",
                            color = Color(0xFFEE4D2D),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = currentUserName,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 120.dp)
                        )
                        if (isAdmin) {
                            IconButton(onClick = onAdminClick) {
                                Icon(
                                    imageVector = Icons.Default.AdminPanelSettings,
                                    contentDescription = "Admin",
                                    tint = Color(0xFFEE4D2D)
                                )
                            }
                        }
                        IconButton(onClick = onLogoutClick) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                                contentDescription = "Log out",
                                tint = Color(0xFFEE4D2D)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            SearchAppBar(
                searchText = searchText,
                onSearchTextChange = onSearchTextChange
            )
        }
    }
}

@Preview
@Composable
private fun TopAppPreview() {
    ProjectTopAppBar(
        onBackButtonClick = {},
        modifier = Modifier
    )
}

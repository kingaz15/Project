package com.example.project.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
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
    onLoginClick: () -> Unit = {},
    onLogoutClick: () -> Unit = {}
) {
    TopAppBar(
        modifier = modifier,
        title = {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.app_name),
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold
                    )

                    // Khu vực hiển thị nút Đăng nhập hoặc tên User + Đăng xuất
                    if (currentUserName == null) {
                        TextButton(onClick = onLoginClick) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = "Đăng nhập",
                                tint = Color(0xFFEE4D2D)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Đăng nhập",
                                color = Color(0xFFEE4D2D),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = currentUserName,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                            IconButton(onClick = onLogoutClick) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                                    contentDescription = "Đăng xuất",
                                    tint = Color(0xFFEE4D2D)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                SearchAppBar(
                    searchText = "Search...",
                    onSearchTextChange = {}
                )
            }
        }
    )
}

@Preview
@Composable
private fun TopAppPreview() {
    ProjectTopAppBar(
        onBackButtonClick = {},
        modifier = Modifier
    )
}
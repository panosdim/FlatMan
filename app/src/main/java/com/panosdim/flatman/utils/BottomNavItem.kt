package com.panosdim.flatman.utils

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Money
import androidx.compose.ui.graphics.vector.ImageVector

sealed class BottomNavItem(var title: String, var icon: ImageVector, var screenRoute: String) {
    data object Home : BottomNavItem("Home", Icons.Default.Home, "home")
    data object Rents : BottomNavItem("Rents", Icons.Default.Money, "rents")
    data object Expenses : BottomNavItem("Expenses", Icons.AutoMirrored.Filled.ReceiptLong, "expenses")
    data object Dashboard : BottomNavItem("Dashboard", Icons.Default.Dashboard, "dashboard")
}
package com.sazconf.campusfix.feature.technician

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector

enum class TechnicianTab(
    val label: String,
    val icon: ImageVector
) {
    DASHBOARD("Dashboard", Icons.Default.Dashboard),
    TASKS("My Tasks", Icons.AutoMirrored.Filled.Assignment),
    NOTIFICATIONS("Alerts", Icons.Default.Notifications),
    ACCOUNT("Account", Icons.Default.AccountCircle)
}

@Composable
fun TechnicianBottomNavigationBar(
    selectedTab: TechnicianTab,
    unreadNotificationsCount: Int,
    onTabSelected: (TechnicianTab) -> Unit,
    modifier: Modifier = Modifier
) {
    NavigationBar(modifier = modifier) {
        TechnicianTab.entries.forEach { tab ->
            NavigationBarItem(
                selected = selectedTab == tab,
                onClick = { onTabSelected(tab) },
                icon = {
                    if (tab == TechnicianTab.NOTIFICATIONS && unreadNotificationsCount > 0) {
                        BadgedBox(
                            badge = {
                                Badge {
                                    Text(
                                        text = if (unreadNotificationsCount > 99) "99+" else unreadNotificationsCount.toString()
                                    )
                                }
                            }
                        ) {
                            Icon(imageVector = tab.icon, contentDescription = tab.label)
                        }
                    } else {
                        Icon(imageVector = tab.icon, contentDescription = tab.label)
                    }
                },
                label = { Text(text = tab.label, maxLines = 1) }
            )
        }
    }
}

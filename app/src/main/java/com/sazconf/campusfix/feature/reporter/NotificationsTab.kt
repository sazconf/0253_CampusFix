package com.sazconf.campusfix.feature.reporter

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sazconf.campusfix.domain.model.NotificationItem

/**
 * In-app notifications screen matching 02_Reporter_Wireframes.puml and FR-030
 * (screen-entry / manual refresh only; mark own notifications read).
 */
@Composable
fun NotificationsTab(
    uiState: NotificationsUiState,
    onRefresh: () -> Unit,
    onMarkAsRead: (Int) -> Unit,
    onOpenComplaint: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Notifications",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (uiState.unreadCount > 0) {
                            "${uiState.unreadCount} unread notification(s)"
                        } else {
                            "All caught up"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onRefresh, enabled = !uiState.isLoading) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Refresh notifications"
                    )
                }
            }
        }

        if (uiState.isLoading) {
            item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
        }

        if (!uiState.errorMessage.isNullOrBlank()) {
            item {
                ReporterErrorBanner(
                    message = uiState.errorMessage,
                    onRetry = onRefresh
                )
            }
        }

        if (uiState.notifications.isEmpty() && !uiState.isLoading) {
            item {
                ReporterEmptyState(
                    icon = Icons.Default.NotificationsNone,
                    title = "No notifications yet",
                    subtitle = "Updates on your submitted complaints will appear here."
                )
            }
        } else {
            items(
                items = uiState.notifications,
                key = { it.id }
            ) { item ->
                NotificationCard(
                    item = item,
                    isMarkingRead = item.id in uiState.markingReadIds,
                    onMarkAsRead = { onMarkAsRead(item.id) },
                    onOpenComplaint = item.complaintId?.let { id ->
                        { onOpenComplaint(id) }
                    }
                )
            }
        }
    }
}

@Composable
private fun NotificationCard(
    item: NotificationItem,
    isMarkingRead: Boolean,
    onMarkAsRead: () -> Unit,
    onOpenComplaint: (() -> Unit)?
) {
    val containerColor = if (item.isRead) {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    } else {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onOpenComplaint != null) Modifier.clickable(onClick = onOpenComplaint)
                else Modifier
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (item.isRead) FontWeight.Medium else FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                if (item.isRead) {
                    Icon(
                        imageVector = Icons.Default.DoneAll,
                        contentDescription = "Read",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Text(
                text = item.message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = formatApiDate(item.createdAt),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (!item.isRead) {
                OutlinedButton(
                    onClick = onMarkAsRead,
                    enabled = !isMarkingRead,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isMarkingRead) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.MarkEmailRead,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = "MARK AS READ")
                    }
                }
            }
        }
    }
}

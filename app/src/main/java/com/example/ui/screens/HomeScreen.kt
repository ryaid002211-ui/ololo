package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*

@Composable
fun HomeScreen(
    onNavigate: (String) -> Unit,
    onOpenRemit: (String) -> Unit,
    onOpenXfer: () -> Unit
) {

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Exact Quick Pay Bar from admin.html
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            QuickActionButton("تسديد مصروف", Modifier.weight(1f).testTag("quick_pay_expense")) {
                onOpenRemit("expense")
            }
            QuickActionButton("تسديد اجارات", Modifier.weight(1f).testTag("quick_pay_rent")) {
                onOpenRemit("rentOwner")
            }
            QuickActionButton("تسديد مورد", Modifier.weight(1f).testTag("quick_pay_supplier")) {
                onOpenRemit("supplier")
            }
            QuickActionButton("استلام من بياع", Modifier.weight(1f).testTag("quick_receive_customer")) {
                onOpenRemit("customer")
            }
        }

        // Exact 2x3 Main Launcher Grid from admin.html
        val mainCards = listOf(
            Triple("الشرائ من الرعيه", "🌾", "purchases"),
            Triple("تقسيم الخرج قديم", "🧮", "expenseInvoice"),
            Triple("موزع القات", "🌿", "pos"),
            Triple("حسابات البياعين", "🧑‍💼", "customers"),
            Triple("حسابات الموردين / والمصروفات", "📒", "accountsHub"),
            Triple("حسابات الاجارات جديد", "🚚", "rentAccounts")
        )
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            mainCards.chunked(2).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowItems.forEach { (title, icon, route) ->
                        HomeLauncherCard(
                            title = title,
                            icon = icon,
                            modifier = Modifier.weight(1f).testTag("launcher_$route"),
                            onClick = { onNavigate(route) }
                        )
                    }
                }
            }
        }

        // North & South Cashbox Cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            HomeLauncherCard(
                title = "الصرافين شمال",
                subtitle = "يمني قديم",
                icon = "⬆️",
                modifier = Modifier.weight(1f).testTag("launcher_cashboxes_north"),
                onClick = { onNavigate("cashboxes") }
            )
            HomeLauncherCard(
                title = "الصرافين جنوب",
                subtitle = "يمني جديد",
                icon = "⬇️",
                modifier = Modifier.weight(1f).testTag("launcher_cashboxes_south"),
                onClick = { onNavigate("cashboxesSouth") }
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun QuickActionButton(
    text: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.primary,
        shadowElevation = 2.dp
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                lineHeight = 14.sp,
                maxLines = 2
            )
        }
    }
}

@Composable
private fun HomeLauncherCard(
    title: String,
    icon: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .heightIn(min = 118.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
        shadowElevation = 4.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                modifier = Modifier.size(50.dp),
                shape = RoundedCornerShape(15.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(text = icon, fontSize = 24.sp)
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                lineHeight = 16.sp,
                maxLines = 2
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

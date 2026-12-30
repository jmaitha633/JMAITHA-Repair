package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.data.catalog.OfficialCatalog
import com.example.ui.components.LabCard
import com.example.ui.components.PolicyNoticeCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.openExternalUrl

@Composable
fun DriverCentreScreen() {
    val context = LocalContext.current
    var filter by remember { mutableStateOf("ALL") }

    val chips = listOf(
        "ALL" to "All Signed Sources",
        "ANDROID_USB" to "Android USB / ADB",
        "WINDOWS_CHIPSET" to "Chipset",
        "WINDOWS_GPU" to "Graphics",
        "OEM_SUPPORT" to "Laptop OEMs"
    )
    val items = if (filter == "ALL") {
        OfficialCatalog.driverSources
    } else {
        OfficialCatalog.driverSources.filter { it.category == filter }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Driver Management Centre",
                subtitle = "Official signed Windows & Android USB driver portals"
            )
        }

        item {
            PolicyNoticeCard(
                title = "Signed Drivers Only",
                message = "Only install WHQL-signed or vendor-verified drivers directly from official manufacturer portals. Never silently install unsigned third-party driver packs."
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(chips) { (key, label) ->
                    FilterChip(
                        selected = filter == key,
                        onClick = { filter = key },
                        label = { Text(label) }
                    )
                }
            }
        }

        items(items, key = { it.officialUrl }) { drv ->
            LabCard {
                Text(drv.vendor, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(2.dp))
                Text(drv.title, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    drv.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { openExternalUrl(context, drv.officialUrl) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Open Official Driver Page")
                }
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }
}

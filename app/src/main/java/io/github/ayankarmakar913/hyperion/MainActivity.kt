package io.github.ayankarmakar913.hyperion

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.ayankarmakar913.hyperion.root.RootShell
import io.github.ayankarmakar913.hyperion.ui.DiagnosticsScreen
import io.github.ayankarmakar913.hyperion.ui.DrivesScreen
import io.github.ayankarmakar913.hyperion.ui.HidGadgetScreen
import io.github.ayankarmakar913.hyperion.ui.theme.HyperionRed
import io.github.ayankarmakar913.hyperion.ui.theme.HyperionTheme
import kotlinx.coroutines.launch

private data class NavTab(val label: String, val icon: ImageVector)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            HyperionTheme {
                HyperionRootGate()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HyperionRootGate() {
    val scope = rememberCoroutineScope()
    var checking by remember { mutableStateOf(true) }
    var rooted by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableIntStateOf(0) }

    fun checkRoot() {
        scope.launch {
            checking = true
            rooted = RootShell.hasRoot()
            checking = false
        }
    }

    LaunchedEffect(Unit) { checkRoot() }

    val tabs = remember {
        listOf(
            NavTab("Drives", Icons.Filled.Storage),
            NavTab("USB HID", Icons.Filled.Usb),
            NavTab("Diagnostics", Icons.Filled.Analytics),
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Hyperion Manager",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "onclite • root-only companion",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        bottomBar = {
            if (rooted) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                ) {
                    tabs.forEachIndexed { index, tab ->
                        NavigationBarItem(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) },
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when {
                checking -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        CircularProgressIndicator()
                        Spacer(Modifier.height(12.dp))
                        Text(
                            "Requesting root shell…",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                !rooted -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            Icons.Filled.Security,
                            contentDescription = null,
                            tint = HyperionRed,
                        )
                        Text(
                            text = "Root Access Required",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Hyperion Manager requires root access via Magisk, KernelSU, or BakaSU to manage drives, configfs USB HID gadgets, SAF roots, and kernel diagnostics.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        Button(onClick = { checkRoot() }) {
                            Text("Retry Root Check")
                        }
                    }
                }
                else -> {
                    when (selectedTab) {
                        0 -> DrivesScreen()
                        1 -> HidGadgetScreen()
                        2 -> DiagnosticsScreen()
                    }
                }
            }
        }
    }
}

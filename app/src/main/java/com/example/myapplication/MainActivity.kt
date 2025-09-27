    package com.example.myapplication

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.myapplication.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                MainApp()
            }
        }
    }
}

@Composable
fun MainApp() {
    var currentScreen by remember { mutableStateOf("wallet") }
    
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = currentScreen == "wallet",
                    onClick = { currentScreen = "wallet" },
                    icon = { Text("Wallet") },
                    label = { Text("Wallet") }
                )
                NavigationBarItem(
                    selected = currentScreen == "swap",
                    onClick = { currentScreen = "swap" },
                    icon = { Text("Swap") },
                    label = { Text("Swap") }
                )
                NavigationBarItem(
                    selected = currentScreen == "history",
                    onClick = { currentScreen = "history" },
                    icon = { Text("History") },
                    label = { Text("History") }
                )
            }
        }
    ) { innerPadding ->
        when (currentScreen) {
            "wallet" -> MetaMaskScreen(
                modifier = Modifier.padding(innerPadding)
            )
            "swap" -> SwapScreen(
                modifier = Modifier.padding(innerPadding)
            )
            "history" -> HistoryScreen(
                modifier = Modifier.padding(innerPadding)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MetaMaskScreen(
    modifier: Modifier = Modifier,
    viewModel: EthereumViewModel = viewModel()
) {
    val connectionState by viewModel.connectionState.collectAsState()
    val selectedAddress by viewModel.selectedAddress.collectAsState()
    val chainId by viewModel.chainId.collectAsState()
    val balance by viewModel.balance.collectAsState()
    val error by viewModel.error.collectAsState()
    
    // Check MetaMask availability on first load
    LaunchedEffect(Unit) {
        viewModel.checkMetaMaskAvailability()
    }
    
    var messageToSign by remember { mutableStateOf("Hello from MetaMask!") }
    var transactionTo by remember { mutableStateOf("0x0000000000000000000000000000000000000000") }
    var transactionValue by remember { mutableStateOf("0x8ac7230489e80000") }
    
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "MetaMask Integration",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        
        // Connection Status Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = when (connectionState) {
                    is ConnectionState.Connected -> MaterialTheme.colorScheme.primaryContainer
                    is ConnectionState.Connecting -> MaterialTheme.colorScheme.secondaryContainer
                    is ConnectionState.Disconnected -> MaterialTheme.colorScheme.errorContainer
                }
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Connection Status",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = when (connectionState) {
                        is ConnectionState.Connected -> "✅ Connected to MetaMask"
                        is ConnectionState.Connecting -> "🔄 Opening MetaMask..."
                        is ConnectionState.Disconnected -> "❌ Not Connected"
                    },
                    style = MaterialTheme.typography.bodyLarge
                )
                if (connectionState is ConnectionState.Connecting) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "If you see 'page doesn't exist' in MetaMask, that's normal. Please approve the connection in MetaMask.",
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
        
        // Connect/Disconnect Button
        Button(
            onClick = {
                if (connectionState is ConnectionState.Connected) {
                    viewModel.disconnect()
                } else {
                    viewModel.connect()
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = connectionState !is ConnectionState.Connecting
        ) {
            Text(
                text = when (connectionState) {
                    is ConnectionState.Connected -> "Disconnect"
                    is ConnectionState.Connecting -> "Connecting..."
                    is ConnectionState.Disconnected -> "Connect to MetaMask"
                }
            )
        }
        
        // Retry Connection Button (shown when there's an error)
        if (error != null && connectionState is ConnectionState.Disconnected) {
            Button(
                onClick = { 
                    viewModel.connect()
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary
                )
            ) {
                Text("Retry Connection")
            }
        }
        
        // Account Information
        if (selectedAddress != null) {
            Card(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "Account Information",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Address: ${selectedAddress?.take(10)}...${selectedAddress?.takeLast(8)}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (chainId != null) {
                        Text(
                            text = "Chain ID: $chainId",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
            
            // Get Balance Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { viewModel.getBalance() },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Get Balance")
                }
                Button(
                    onClick = { viewModel.getBalanceAlternative() },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary
                    )
                ) {
                    Text("Alt Method")
                }
            }
            
            if (balance != null) {
                Card(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(
                            text = "Balance",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = balance ?: "0",
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
            }
            
            // Sign Message Section
            Card(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "Sign Message",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = messageToSign,
                        onValueChange = { messageToSign = it },
                        label = { Text("Message to sign") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = { viewModel.signMessage(messageToSign) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Sign Message")
                    }
                }
            }
            
            // Send Transaction Section
            Card(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "Send Transaction",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = transactionTo,
                        onValueChange = { transactionTo = it },
                        label = { Text("To Address") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = transactionValue,
                        onValueChange = { transactionValue = it },
                        label = { Text("Value (in wei)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = { viewModel.sendTransaction(transactionTo, transactionValue) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Send Transaction")
                    }
                }
            }
            
            // Switch Chain Section
            Card(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "Switch Chain",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { viewModel.switchChain("0x1") },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Ethereum")
                        }
                        Button(
                            onClick = { viewModel.switchChain("0x89") },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Polygon")
                        }
                    }
                }
            }
        }
        
        // Connection Instructions
        if (connectionState is ConnectionState.Disconnected) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "How to Connect",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "1. Make sure MetaMask mobile app is installed",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "2. Tap 'Connect to MetaMask' button",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "3. If you see 'page doesn't exist' - that's normal!",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "4. Approve the connection in MetaMask",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "5. Return to this app - you should be connected!",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
        
        // Debug Information
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    text = "Debug Information",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Connection State: $connectionState",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "Selected Address: ${selectedAddress ?: "None"}",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "Chain ID: ${chainId ?: "None"}",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "Balance: ${balance ?: "Not loaded"}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
        
        // Error Display
        if (error != null) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "Error",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    Text(
                        text = error ?: "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun MetaMaskScreenPreview() {
    MyApplicationTheme {
        MetaMaskScreen()
    }
}
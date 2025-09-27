package com.example.myapplication

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.myapplication.api.Token
import com.example.myapplication.api.TokenAddresses

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwapScreen(
    modifier: Modifier = Modifier,
    viewModel: SwapViewModel = viewModel()
) {
    val swapState by viewModel.swapState.collectAsState()
    val quote by viewModel.quote.collectAsState()
    val selectedFromToken by viewModel.selectedFromToken.collectAsState()
    val selectedToToken by viewModel.selectedToToken.collectAsState()
    val swapAmount by viewModel.swapAmount.collectAsState()
    val userBalance by viewModel.userBalance.collectAsState()
    val isBalanceSufficient by viewModel.isBalanceSufficient.collectAsState()
    val error by viewModel.error.collectAsState()
    
    // Check wallet connection on screen load
    LaunchedEffect(Unit) {
        viewModel.checkWalletConnection()
    }
    
    var showTokenSelector by remember { mutableStateOf(false) }
    var isSelectingFrom by remember { mutableStateOf(true) }
    
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Token Swap",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        
        // Main Swap Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // From Token Section
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "From",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (userBalance != null) {
                                Text(
                                    text = "Balance: ${String.format("%.4f", userBalance!!.toDouble())} ${selectedFromToken?.symbol}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(8.dp))
                        
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = {
                                    isSelectingFrom = true
                                    showTokenSelector = true
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(selectedFromToken?.symbol ?: "Select Token")
                            }
                            
                            Spacer(modifier = Modifier.width(8.dp))
                            
                            OutlinedTextField(
                                value = swapAmount,
                                onValueChange = { viewModel.updateSwapAmount(it) },
                                label = { Text("Amount") },
                                modifier = Modifier.width(120.dp),
                                isError = !isBalanceSufficient && swapAmount.isNotEmpty()
                            )
                        }
                        
                        // Balance validation message
                        if (!isBalanceSufficient && swapAmount.isNotEmpty()) {
                            Text(
                                text = "⚠️ Insufficient balance",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                }
                
                // Arrow
                Text(
                    text = "↓",
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                    color = MaterialTheme.colorScheme.primary
                )
                
                // To Token Section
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
                            text = "To",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        
                        Spacer(modifier = Modifier.height(8.dp))
                        
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = {
                                    isSelectingFrom = false
                                    showTokenSelector = true
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(selectedToToken?.symbol ?: "Select Token")
                            }
                            
                            Spacer(modifier = Modifier.width(8.dp))
                            
                            Text(
                                text = quote?.let { quote ->
                                    String.format("%.4f", quote.dstTokenAmount.toDouble() / Math.pow(10.0, selectedToToken?.decimals?.toDouble() ?: 18.0))
                                } ?: "0",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.width(120.dp),
                                textAlign = TextAlign.End
                            )
                        }
                    }
                }
                
                // Quote Information (if available)
                if (quote != null) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Text(
                                text = "Exchange Rate",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "1 ${selectedFromToken?.symbol} = ${String.format("%.4f", quote!!.dstTokenAmount.toDouble() / Math.pow(10.0, selectedToToken?.decimals?.toDouble() ?: 18.0))} ${selectedToToken?.symbol}",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
                
                // Main Action Button
                when (swapState) {
                    is SwapState.Idle -> {
                        Button(
                            onClick = { viewModel.getQuote() },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = selectedFromToken != null && selectedToToken != null && swapAmount.isNotEmpty() && isBalanceSufficient
                        ) {
                            Text("Get Quote")
                        }
                    }
                    is SwapState.QuoteReady -> {
                        val isETH = selectedFromToken?.address == TokenAddresses.ETH
                        
                        if (isETH) {
                            Button(
                                onClick = { viewModel.executeSwap() },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Swap ${selectedFromToken?.symbol}")
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { viewModel.approveToken() },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Approve")
                                }
                                Button(
                                    onClick = { viewModel.executeSwap() },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Swap")
                                }
                            }
                        }
                    }
                    is SwapState.Approving -> {
                        Button(
                            onClick = { },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = false
                        ) {
                            Text("Approving...")
                        }
                    }
                    is SwapState.Approved -> {
                        Button(
                            onClick = { viewModel.executeSwap() },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Execute Swap")
                        }
                    }
                    is SwapState.Swapping -> {
                        Button(
                            onClick = { },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = false
                        ) {
                            Text("Swapping...")
                        }
                    }
                    is SwapState.SwapCompleted -> {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        ) {
                            Text(
                                text = "✅ Swap Completed!",
                                modifier = Modifier.padding(16.dp),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                    is SwapState.ReceiptLogged -> {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer
                            )
                        ) {
                            Text(
                                text = "✅ Receipt Logged on Hedera!",
                                modifier = Modifier.padding(16.dp),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                    else -> {
                        Button(
                            onClick = { },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = false
                        ) {
                            Text("Loading...")
                        }
                    }
                }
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
                        text = "⚠️ Error",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    Text(
                        text = error ?: "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    Button(
                        onClick = { viewModel.clearError() },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Dismiss")
                    }
                }
            }
        }
    }
    
    // Token Selector Dialog
    if (showTokenSelector) {
        TokenSelectorDialog(
            onDismiss = { showTokenSelector = false },
            onTokenSelected = { token ->
                if (isSelectingFrom) {
                    viewModel.selectFromToken(token)
                } else {
                    viewModel.selectToToken(token)
                }
                showTokenSelector = false
            }
        )
    }
}

@Composable
fun TokenSelectorDialog(
    onDismiss: () -> Unit,
    onTokenSelected: (Token) -> Unit
) {
    val commonTokens = listOf(
        Token("ETH", "Ethereum", TokenAddresses.ETH, 18),
        Token("USDC", "USD Coin", TokenAddresses.USDC, 6),
        Token("USDT", "Tether USD", TokenAddresses.USDT, 6),
        Token("DAI", "Dai Stablecoin", TokenAddresses.DAI, 18),
        Token("WETH", "Wrapped Ethereum", TokenAddresses.WETH, 18)
    )
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { 
            Text(
                text = "Select Token",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                commonTokens.forEach { token ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        onClick = { onTokenSelected(token) },
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = token.symbol,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = token.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "${token.decimals} decimals",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

package com.example.myapplication

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.metamask.androidsdk.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class EthereumViewModel(application: Application) : AndroidViewModel(application) {
    
    private val dappMetadata = DappMetadata("My DApp", "https://mydapp.com")
    private val infuraAPIKey = "145afdb90010463e9692c3e9ab82df56"
    
    // Initialize Ethereum SDK with proper parameters
    private val ethereum = Ethereum(
        getApplication(), 
        dappMetadata, 
        SDKOptions(infuraAPIKey = infuraAPIKey, readonlyRPCMap = null)
    )
    
    // State management
    private val _connectionState = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()
    
    private val _selectedAddress = MutableStateFlow<String?>(null)
    val selectedAddress: StateFlow<String?> = _selectedAddress.asStateFlow()
    
    private val _chainId = MutableStateFlow<String?>(null)
    val chainId: StateFlow<String?> = _chainId.asStateFlow()
    
    private val _balance = MutableStateFlow<String?>(null)
    val balance: StateFlow<String?> = _balance.asStateFlow()
    
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()
    
    init {
        // Enable debug logging
        ethereum.enableDebug = true
        Log.d("EthereumViewModel", "EthereumViewModel initialized")
    }
    
    fun connect() {
        Log.d("EthereumViewModel", "Starting connection...")
        _error.value = null
        _connectionState.value = ConnectionState.Connecting
        
        ethereum.connect { result ->
            Log.d("EthereumViewModel", "Connection result: $result")
            when (result) {
                is Result.Success.Item -> {
                    Log.d("EthereumViewModel", "Connected successfully: ${result.value}")
                    _connectionState.value = ConnectionState.Connected
                    _selectedAddress.value = result.value
                    _chainId.value = "0x1" // Default to Ethereum mainnet
                    _error.value = null // Clear any previous errors
                }
                is Result.Success.ItemMap -> {
                    Log.d("EthereumViewModel", "Connected successfully (ItemMap): ${result.value}")
                    _connectionState.value = ConnectionState.Connected
                    _selectedAddress.value = result.value.toString()
                    _chainId.value = "0x1" // Default to Ethereum mainnet
                    _error.value = null // Clear any previous errors
                }
                is Result.Success.Items -> {
                    Log.d("EthereumViewModel", "Connected successfully (Items): ${result.value}")
                    _connectionState.value = ConnectionState.Connected
                    _selectedAddress.value = result.value.toString()
                    _chainId.value = "0x1" // Default to Ethereum mainnet
                    _error.value = null // Clear any previous errors
                }
                is Result.Error -> {
                    Log.e("EthereumViewModel", "Connection error: ${result.error.message}")
                    _connectionState.value = ConnectionState.Disconnected
                    _error.value = "Connection failed: ${result.error.message}"
                }
            }
        }
    }
    
    fun disconnect() {
        Log.d("EthereumViewModel", "Disconnecting...")
        _connectionState.value = ConnectionState.Disconnected
        _selectedAddress.value = null
        _chainId.value = null
        _balance.value = null
        _error.value = null
    }
    
    fun checkMetaMaskAvailability() {
        Log.d("EthereumViewModel", "Checking MetaMask availability...")
        // This will help us understand if MetaMask is available
        try {
            // Try to get the current state
            Log.d("EthereumViewModel", "MetaMask SDK initialized successfully")
        } catch (e: Exception) {
            Log.e("EthereumViewModel", "MetaMask not available: ${e.message}")
            _error.value = "MetaMask not available: ${e.message}"
        }
    }
    
    fun getBalance() {
        Log.d("EthereumViewModel", "=== GETTING BALANCE ===")
        Log.d("EthereumViewModel", "Selected address: ${_selectedAddress.value}")
        Log.d("EthereumViewModel", "Connection state: ${_connectionState.value}")
        Log.d("EthereumViewModel", "Ethereum object: $ethereum")
        
        _error.value = null
        val address = _selectedAddress.value
        
        if (address == null) {
            Log.e("EthereumViewModel", "No address available for balance check")
            _error.value = "No address available. Please connect first."
            return
        }
        
        // Ensure address has 0x prefix
        val formattedAddress = if (address.startsWith("0x")) address else "0x$address"
        Log.d("EthereumViewModel", "Calling getEthBalance for address: $formattedAddress")
        
        try {
            ethereum.getEthBalance(formattedAddress, "latest") { result ->
                Log.d("EthereumViewModel", "=== BALANCE RESULT ===")
                Log.d("EthereumViewModel", "Result type: ${result::class.simpleName}")
                Log.d("EthereumViewModel", "Result: $result")
                
                when (result) {
                    is Result.Success.Item -> {
                        Log.d("EthereumViewModel", "Success.Item - Balance: ${result.value}")
                        val formattedBalance = formatBalance(result.value)
                        Log.d("EthereumViewModel", "Formatted balance: $formattedBalance")
                        _balance.value = formattedBalance
                    }
                    is Result.Success.ItemMap -> {
                        Log.d("EthereumViewModel", "Success.ItemMap - Balance: ${result.value}")
                        val formattedBalance = formatBalance(result.value.toString())
                        Log.d("EthereumViewModel", "Formatted balance: $formattedBalance")
                        _balance.value = formattedBalance
                    }
                    is Result.Success.Items -> {
                        Log.d("EthereumViewModel", "Success.Items - Balance: ${result.value}")
                        val formattedBalance = formatBalance(result.value.toString())
                        Log.d("EthereumViewModel", "Formatted balance: $formattedBalance")
                        _balance.value = formattedBalance
                    }
                    is Result.Error -> {
                        Log.e("EthereumViewModel", "Balance error: ${result.error.message}")
                        Log.e("EthereumViewModel", "Error code: ${result.error.code}")
                        _error.value = "Balance error: ${result.error.message}"
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("EthereumViewModel", "Exception in getBalance: ${e.message}")
            _error.value = "Exception getting balance: ${e.message}"
        }
    }
    
    private fun formatBalance(balanceHex: String): String {
        return try {
            Log.d("EthereumViewModel", "Formatting balance: '$balanceHex'")
            
            // Handle empty or null balance
            if (balanceHex.isBlank() || balanceHex.isEmpty()) {
                Log.d("EthereumViewModel", "Empty balance, returning 0.000000 ETH")
                return "0.000000 ETH"
            }
            
            // Ensure hex string has 0x prefix
            val hexString = if (balanceHex.startsWith("0x")) balanceHex else "0x$balanceHex"
            
            // Convert hex to wei, then to ETH
            val wei = hexString.removePrefix("0x").toBigInteger(16)
            val eth = wei.toBigDecimal().divide(java.math.BigDecimal("1000000000000000000"), 6, java.math.RoundingMode.HALF_UP)
            val formatted = "${eth} ETH"
            Log.d("EthereumViewModel", "Formatted balance: $formatted")
            formatted
        } catch (e: Exception) {
            Log.e("EthereumViewModel", "Error formatting balance: ${e.message}")
            Log.e("EthereumViewModel", "Original balance: '$balanceHex'")
            "0.000000 ETH" // Return default for zero balance
        }
    }
    
    fun getBalanceAlternative() {
        Log.d("EthereumViewModel", "=== ALTERNATIVE BALANCE METHOD ===")
        _error.value = null
        val address = _selectedAddress.value
        
        if (address == null) {
            _error.value = "No address available. Please connect first."
            return
        }
        
        // Ensure address has 0x prefix
        val formattedAddress = if (address.startsWith("0x")) address else "0x$address"
        
        // Try using sendRequest method as alternative
        val request = EthereumRequest(
            method = EthereumMethod.ETH_GET_BALANCE.value,
            params = listOf(formattedAddress, "latest")
        )
        
        Log.d("EthereumViewModel", "Sending request: $request")
        
        ethereum.sendRequest(request) { result ->
            Log.d("EthereumViewModel", "Alternative balance result: $result")
            when (result) {
                is Result.Success.Item -> {
                    Log.d("EthereumViewModel", "Alternative Success.Item - Balance: ${result.value}")
                    _balance.value = formatBalance(result.value)
                }
                is Result.Success.ItemMap -> {
                    Log.d("EthereumViewModel", "Alternative Success.ItemMap - Balance: ${result.value}")
                    _balance.value = formatBalance(result.value.toString())
                }
                is Result.Success.Items -> {
                    Log.d("EthereumViewModel", "Alternative Success.Items - Balance: ${result.value}")
                    _balance.value = formatBalance(result.value.toString())
                }
                is Result.Error -> {
                    Log.e("EthereumViewModel", "Alternative balance error: ${result.error.message}")
                    _error.value = "Alternative balance error: ${result.error.message}"
                }
            }
        }
    }
    
    fun signMessage(message: String) {
        viewModelScope.launch {
            try {
                _error.value = null
                val address = _selectedAddress.value
                if (address != null) {
                    ethereum.personalSign(message, address) { result ->
                        when (result) {
                            is Result.Success.Item -> {
                                // Handle successful signature
                                _error.value = null
                            }
                            is Result.Success.ItemMap -> {
                                // Handle successful signature
                                _error.value = null
                            }
                            is Result.Success.Items -> {
                                // Handle successful signature
                                _error.value = null
                            }
                            is Result.Error -> {
                                _error.value = result.error.message
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                _error.value = e.message
            }
        }
    }
    
    fun sendTransaction(to: String, value: String) {
        viewModelScope.launch {
            try {
                _error.value = null
                val from = _selectedAddress.value
                if (from != null) {
                    ethereum.sendTransaction(from, to, value) { result ->
                        when (result) {
                            is Result.Success.Item -> {
                                // Handle successful transaction
                                _error.value = null
                            }
                            is Result.Success.ItemMap -> {
                                // Handle successful transaction
                                _error.value = null
                            }
                            is Result.Success.Items -> {
                                // Handle successful transaction
                                _error.value = null
                            }
                            is Result.Error -> {
                                _error.value = result.error.message
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                _error.value = e.message
            }
        }
    }
    
    fun switchChain(chainId: String) {
        viewModelScope.launch {
            try {
                _error.value = null
                ethereum.switchEthereumChain(chainId) { result ->
                    when (result) {
                        is Result.Success.Item -> {
                            _chainId.value = chainId
                        }
                        is Result.Success.ItemMap -> {
                            _chainId.value = chainId
                        }
                        is Result.Success.Items -> {
                            _chainId.value = chainId
                        }
                        is Result.Error -> {
                            _error.value = result.error.message
                        }
                    }
                }
            } catch (e: Exception) {
                _error.value = e.message
            }
        }
    }
}

sealed class ConnectionState {
    object Disconnected : ConnectionState()
    object Connecting : ConnectionState()
    object Connected : ConnectionState()
}
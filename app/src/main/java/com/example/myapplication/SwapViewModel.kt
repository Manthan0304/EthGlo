package com.example.myapplication

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.api.OneInchApiService
import com.example.myapplication.api.QuoteResponse
import com.example.myapplication.api.SwapTransactionResponse
import com.example.myapplication.api.ApproveTransactionResponse
import com.example.myapplication.api.Token
import com.example.myapplication.api.TokenAddresses
import com.example.myapplication.api.PolygonTokenAddresses
import com.example.myapplication.data.Receipt
import com.example.myapplication.data.SwapDetails
import com.example.myapplication.data.UserIdentity
import com.example.myapplication.hedera.HederaService
import io.metamask.androidsdk.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.math.BigInteger
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import okhttp3.Interceptor
import java.net.Proxy

class SwapViewModel(application: Application) : AndroidViewModel(application) {
    
    // 1inch API service
    private val oneInchApi: OneInchApiService
    
    // Hedera service
    private val hederaService: HederaService
    
    // MetaMask Ethereum SDK - use shared instance
    private val ethereum: Ethereum
    
    // State management
    private val _swapState = MutableStateFlow<SwapState>(SwapState.Idle)
    val swapState: StateFlow<SwapState> = _swapState.asStateFlow()
    
    private val _quote = MutableStateFlow<QuoteResponse?>(null)
    val quote: StateFlow<QuoteResponse?> = _quote.asStateFlow()
    
    private val _selectedFromToken = MutableStateFlow<Token?>(null)
    val selectedFromToken: StateFlow<Token?> = _selectedFromToken.asStateFlow()
    
    private val _selectedToToken = MutableStateFlow<Token?>(null)
    val selectedToToken: StateFlow<Token?> = _selectedToToken.asStateFlow()
    
    private val _swapAmount = MutableStateFlow("")
    val swapAmount: StateFlow<String> = _swapAmount.asStateFlow()
    
    private val _userIdentity = MutableStateFlow<UserIdentity?>(null)
    val userIdentity: StateFlow<UserIdentity?> = _userIdentity.asStateFlow()
    
    private val _receipts = MutableStateFlow<List<Receipt>>(emptyList())
    val receipts: StateFlow<List<Receipt>> = _receipts.asStateFlow()
    
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()
    
    private val _userBalance = MutableStateFlow<String?>(null)
    val userBalance: StateFlow<String?> = _userBalance.asStateFlow()
    
    private val _isBalanceSufficient = MutableStateFlow(false)
    val isBalanceSufficient: StateFlow<Boolean> = _isBalanceSufficient.asStateFlow()
    
    init {
        // Initialize 1inch API
        val loggingInterceptor = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }
        
        // Add API key interceptor for 1inch
        val apiKeyInterceptor = Interceptor { chain ->
            val request = chain.request().newBuilder()
                .addHeader("Authorization", "Bearer 3T7z7yeDMd35XLNZhUrBxBx0qBXm490T") // Your 1inch API key
                .addHeader("Accept", "application/json")
                .addHeader("Content-Type", "application/json")
                .addHeader("User-Agent", "SwapDApp/1.0")
                .build()
            chain.proceed(request)
        }
        
        val client = OkHttpClient.Builder()
            .addInterceptor(loggingInterceptor)
            .addInterceptor(apiKeyInterceptor)
            .proxy(Proxy.NO_PROXY) // Disable proxy to fix "No proxy config found" error
            .build()
            
        val retrofit = Retrofit.Builder()
            .baseUrl("https://api.1inch.dev/")
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
        oneInchApi = retrofit.create(OneInchApiService::class.java)
        
        Log.d("SwapViewModel", "1inch API initialized with base URL: https://api.1inch.dev/")
        Log.d("SwapViewModel", "Using 1inch Fusion+ Quoter API v1.1 with authentication (MAINNET)")
        
        // Initialize Hedera service (replace with your actual values)
        hederaService = HederaService(
            hederaRpcUrl = "https://testnet.mirrornode.hedera.com/api/v1/",
            contractAddress = "0xEe58d185f59e01034527d95FDd85236fa245Ea9f", // Replace with your deployed contract address
            privateKey = "80f0f86f7214a7d1549b288d56e8327b38f959211f30409ae5415e21bab4ecf1" // Replace with your actual private key (64 characters hex)
        )
        
        // Initialize MetaMask SDK with same configuration as EthereumViewModel
        val dappMetadata = DappMetadata("My DApp", "https://mydapp.com")
        ethereum = Ethereum(
            getApplication(),
            dappMetadata,
            SDKOptions(infuraAPIKey = "145afdb90010463e9692c3e9ab82df56", readonlyRPCMap = null)
        )
        
        // Set default tokens
        _selectedFromToken.value = Token("ETH", "Ethereum", TokenAddresses.ETH, 18)
        _selectedToToken.value = Token("USDC", "USD Coin", TokenAddresses.USDC, 6)
    }
    
    fun updateSwapAmount(amount: String) {
        Log.d("SwapViewModel", "Setting swap amount: $amount")
        _swapAmount.value = amount
        
        // Check if balance is sufficient
        checkBalanceSufficiency(amount)
        
        if (amount.isNotEmpty() && _selectedFromToken.value != null && _selectedToToken.value != null) {
            Log.d("SwapViewModel", "Amount and tokens set, calling getQuote()")
            getQuote()
        } else {
            Log.d("SwapViewModel", "Missing requirements - Amount: ${amount.isNotEmpty()}, FromToken: ${_selectedFromToken.value != null}, ToToken: ${_selectedToToken.value != null}")
        }
    }
    
    fun selectFromToken(token: Token) {
        Log.d("SwapViewModel", "Selected FROM token: ${token.symbol} (${token.address})")
        _selectedFromToken.value = token
        getUserBalance() // Get balance for the new token
        if (_swapAmount.value.isNotEmpty() && _selectedToToken.value != null) {
            getQuote()
        }
    }
    
    fun selectToToken(token: Token) {
        Log.d("SwapViewModel", "Selected TO token: ${token.symbol} (${token.address})")
        _selectedToToken.value = token
        if (_swapAmount.value.isNotEmpty() && _selectedFromToken.value != null) {
            getQuote()
        }
    }
    
    fun getQuote() {
        viewModelScope.launch {
            try {
                _swapState.value = SwapState.LoadingQuote
                _error.value = null
                
                val fromToken = _selectedFromToken.value ?: return@launch
                val toToken = _selectedToToken.value ?: return@launch
                val amount = _swapAmount.value
                
                Log.d("SwapViewModel", "=== GETTING QUOTE ===")
                Log.d("SwapViewModel", "From Token: ${fromToken.symbol} (${fromToken.address})")
                Log.d("SwapViewModel", "To Token: ${toToken.symbol} (${toToken.address})")
                Log.d("SwapViewModel", "Amount: $amount")
                
                if (amount.isEmpty()) {
                    Log.d("SwapViewModel", "Amount is empty, returning")
                    return@launch
                }
                
                // Convert amount to wei
                val amountWei = (amount.toDouble() * Math.pow(10.0, fromToken.decimals.toDouble())).toLong().toString()
                Log.d("SwapViewModel", "Amount in Wei: $amountWei")
                Log.d("SwapViewModel", "Token Decimals: ${fromToken.decimals}")
                
                Log.d("SwapViewModel", "Calling 1inch Fusion+ API...")
                
                // Map destination token to Polygon address
                val dstTokenAddress = when (toToken.symbol) {
                    "USDC" -> PolygonTokenAddresses.USDC
                    "USDT" -> PolygonTokenAddresses.USDT
                    "DAI" -> PolygonTokenAddresses.DAI
                    "WETH" -> PolygonTokenAddresses.WETH
                    else -> toToken.address // Fallback to original address
                }
                
                Log.d("SwapViewModel", "Source Chain: 1 (Ethereum Mainnet)")
                Log.d("SwapViewModel", "Destination Chain: 137 (Polygon Mainnet)")
                Log.d("SwapViewModel", "Source Token: ${fromToken.address}")
                Log.d("SwapViewModel", "Destination Token: $dstTokenAddress")
                Log.d("SwapViewModel", "Amount: $amountWei")
                
                val response = oneInchApi.getQuote(
                    srcChain = 1, // Ethereum mainnet (supported by Fusion+)
                    dstChain = 137, // Polygon mainnet (supported by Fusion+)
                    srcTokenAddress = fromToken.address,
                    dstTokenAddress = dstTokenAddress,
                    amount = amountWei,
                    walletAddress = "0x0000000000000000000000000000000000000000", // Default wallet address
                    enableEstimate = false,
                    fee = 0
                )
                
                Log.d("SwapViewModel", "=== API RESPONSE ===")
                Log.d("SwapViewModel", "Response Code: ${response.code()}")
                Log.d("SwapViewModel", "Response Message: ${response.message()}")
                Log.d("SwapViewModel", "Response Headers: ${response.headers()}")
                
                if (response.isSuccessful) {
                    val quoteBody = response.body()
                    Log.d("SwapViewModel", "Quote Body: $quoteBody")
                    _quote.value = quoteBody
                    _swapState.value = SwapState.QuoteReady
                    Log.d("SwapViewModel", "Quote received successfully")
                } else {
                    val errorBody = response.errorBody()?.string()
                    Log.e("SwapViewModel", "API Error: ${response.code()} - ${response.message()}")
                    Log.e("SwapViewModel", "Error Body: $errorBody")
                    _error.value = "Failed to get quote: ${response.code()} - ${response.message()}\nError: $errorBody"
                    _swapState.value = SwapState.Error
                }
            } catch (e: Exception) {
                Log.e("SwapViewModel", "Exception in getQuote: ${e.message}", e)
                _error.value = "Error getting quote: ${e.message}"
                _swapState.value = SwapState.Error
            }
        }
    }
    
    fun approveToken() {
        viewModelScope.launch {
            try {
                _swapState.value = SwapState.Approving
                _error.value = null
                
                val fromToken = _selectedFromToken.value ?: return@launch
                val amount = _swapAmount.value
                
                if (amount.isEmpty()) return@launch
                
                // Check if token is ETH (native token doesn't need approval)
                if (fromToken.address == TokenAddresses.ETH) {
                    Log.d("SwapViewModel", "ETH doesn't need approval, skipping...")
                    _swapState.value = SwapState.Approved
                    return@launch
                }
                
                val amountWei = (amount.toDouble() * Math.pow(10.0, fromToken.decimals.toDouble())).toLong().toString()
                
                Log.d("SwapViewModel", "Getting approval transaction for ${fromToken.symbol}...")
                
                val response = oneInchApi.getApproveTransaction(
                    chainId = 1, // Ethereum mainnet
                    tokenAddress = fromToken.address,
                    amount = amountWei
                )
                
                if (response.isSuccessful) {
                    val approveTx = response.body()
                    if (approveTx != null) {
                        // Send approval transaction through MetaMask
                        sendApprovalTransaction(approveTx)
                    }
                } else {
                    val errorBody = response.errorBody()?.string()
                    Log.e("SwapViewModel", "Approval API Error: ${response.code()} - ${response.message()}")
                    Log.e("SwapViewModel", "Error Body: $errorBody")
                    _error.value = "Failed to get approval transaction: ${response.message()}\nError: $errorBody"
                    _swapState.value = SwapState.Error
                }
            } catch (e: Exception) {
                Log.e("SwapViewModel", "Error approving token: ${e.message}")
                _error.value = "Error approving token: ${e.message}"
                _swapState.value = SwapState.Error
            }
        }
    }
    
    private fun sendApprovalTransaction(approveTx: ApproveTransactionResponse) {
        ethereum.sendTransaction(
            from = ethereum.selectedAddress ?: "",
            to = approveTx.to,
            value = approveTx.value
        ) { result ->
            when (result) {
                is Result.Success.Item -> {
                    Log.d("SwapViewModel", "Approval transaction sent: ${result.value}")
                    _swapState.value = SwapState.Approved
                }
                is Result.Success.ItemMap -> {
                    Log.d("SwapViewModel", "Approval transaction sent (ItemMap): ${result.value}")
                    _swapState.value = SwapState.Approved
                }
                is Result.Success.Items -> {
                    Log.d("SwapViewModel", "Approval transaction sent (Items): ${result.value}")
                    _swapState.value = SwapState.Approved
                }
                is Result.Error -> {
                    Log.e("SwapViewModel", "Approval transaction failed: ${result.error.message}")
                    _error.value = "Approval failed: ${result.error.message}"
                    _swapState.value = SwapState.Error
                }
            }
        }
    }
    
    fun executeSwap() {
        viewModelScope.launch {
            try {
                _swapState.value = SwapState.Swapping
                _error.value = null
                
                val fromToken = _selectedFromToken.value ?: return@launch
                val toToken = _selectedToToken.value ?: return@launch
                val amount = _swapAmount.value
                val userAddress = ethereum.selectedAddress
                
                if (amount.isEmpty()) return@launch
                if (userAddress.isNullOrEmpty()) {
                    Log.d("SwapViewModel", "No wallet address found, checking connection state...")
                    _error.value = "Please connect your wallet first. Make sure MetaMask is connected and try again."
                    _swapState.value = SwapState.Error
                    return@launch
                }
                
                Log.d("SwapViewModel", "Wallet connected with address: $userAddress")
                
                val amountWei = (amount.toDouble() * Math.pow(10.0, fromToken.decimals.toDouble())).toLong().toString()
                
                Log.d("SwapViewModel", "Executing swap with user address: $userAddress")
                
                val response = oneInchApi.getSwapTransaction(
                    chain = 1, // Ethereum mainnet
                    src = fromToken.address,
                    dst = toToken.address,
                    amount = amountWei,
                    from = userAddress,
                    slippage = 1.0, // 1% slippage
                    includeTokensInfo = true,
                    includeProtocols = true,
                    includeGas = true
                )
                
                if (response.isSuccessful) {
                    val swapTx = response.body()
                    if (swapTx != null) {
                        // Send swap transaction through MetaMask
                        sendSwapTransaction(swapTx)
                    }
                } else {
                    _error.value = "Failed to get swap transaction: ${response.message()}"
                    _swapState.value = SwapState.Error
                }
            } catch (e: Exception) {
                Log.e("SwapViewModel", "Error executing swap: ${e.message}")
                _error.value = "Error executing swap: ${e.message}"
                _swapState.value = SwapState.Error
            }
        }
    }
    
    private fun sendSwapTransaction(swapTx: SwapTransactionResponse) {
        ethereum.sendTransaction(
            from = swapTx.tx.from,
            to = swapTx.tx.to,
            value = swapTx.tx.value
        ) { result ->
            when (result) {
                is Result.Success.Item -> {
                    val txHash = result.value
                    Log.d("SwapViewModel", "Swap transaction sent: $txHash")
                    _swapState.value = SwapState.SwapCompleted
                    
                    // Log receipt on Hedera
                    logReceiptOnHedera(txHash)
                }
                is Result.Success.ItemMap -> {
                    val txHash = result.value.toString()
                    Log.d("SwapViewModel", "Swap transaction sent (ItemMap): $txHash")
                    _swapState.value = SwapState.SwapCompleted
                    
                    // Log receipt on Hedera
                    logReceiptOnHedera(txHash)
                }
                is Result.Success.Items -> {
                    val txHash = result.value.toString()
                    Log.d("SwapViewModel", "Swap transaction sent (Items): $txHash")
                    _swapState.value = SwapState.SwapCompleted
                    
                    // Log receipt on Hedera
                    logReceiptOnHedera(txHash)
                }
                is Result.Error -> {
                    Log.e("SwapViewModel", "Swap transaction failed: ${result.error.message}")
                    _error.value = "Swap failed: ${result.error.message}"
                    _swapState.value = SwapState.Error
                }
            }
        }
    }
    
    private fun logReceiptOnHedera(txHash: String) {
        viewModelScope.launch {
            try {
                val userAddress = ethereum.selectedAddress ?: return@launch
                val ensName = _userIdentity.value?.ensName ?: ""
                val swapDetails = createSwapDetailsString(txHash)
                val timestamp = System.currentTimeMillis() / 1000
                
                val result = hederaService.logReceipt(
                    userAddress = userAddress,
                    ensName = ensName,
                    swapDetails = swapDetails,
                    timestamp = timestamp
                )
                
                if (result.isSuccess) {
                    Log.d("SwapViewModel", "Receipt logged on Hedera: ${result.getOrNull()}")
                    _swapState.value = SwapState.ReceiptLogged
                } else {
                    Log.e("SwapViewModel", "Failed to log receipt: ${result.exceptionOrNull()}")
                    _error.value = "Failed to log receipt: ${result.exceptionOrNull()?.message}"
                }
            } catch (e: Exception) {
                Log.e("SwapViewModel", "Error logging receipt: ${e.message}")
                _error.value = "Error logging receipt: ${e.message}"
            }
        }
    }
    
    private fun createSwapDetailsString(txHash: String): String {
        val fromToken = _selectedFromToken.value ?: return ""
        val toToken = _selectedToToken.value ?: return ""
        val amount = _swapAmount.value
        
        return "Swap: $amount ${fromToken.symbol} -> ${toToken.symbol} (TX: $txHash)"
    }
    
    fun createIdentity(ensName: String, did: String) {
        viewModelScope.launch {
            try {
                _swapState.value = SwapState.CreatingIdentity
                _error.value = null
                
                val result = hederaService.createIdentity(ensName, did)
                
                if (result.isSuccess) {
                    Log.d("SwapViewModel", "Identity created: ${result.getOrNull()}")
                    _swapState.value = SwapState.IdentityCreated
                    loadUserIdentity()
                } else {
                    Log.e("SwapViewModel", "Failed to create identity: ${result.exceptionOrNull()}")
                    _error.value = "Failed to create identity: ${result.exceptionOrNull()?.message}"
                    _swapState.value = SwapState.Error
                }
            } catch (e: Exception) {
                Log.e("SwapViewModel", "Error creating identity: ${e.message}")
                _error.value = "Error creating identity: ${e.message}"
                _swapState.value = SwapState.Error
            }
        }
    }
    
    fun loadUserIdentity() {
        viewModelScope.launch {
            try {
                val userAddress = ethereum.selectedAddress ?: return@launch
                
                val result = hederaService.getIdentity(userAddress)
                
                if (result.isSuccess) {
                    _userIdentity.value = result.getOrNull()
                    Log.d("SwapViewModel", "User identity loaded: ${result.getOrNull()}")
                } else {
                    Log.e("SwapViewModel", "Failed to load identity: ${result.exceptionOrNull()}")
                }
            } catch (e: Exception) {
                Log.e("SwapViewModel", "Error loading identity: ${e.message}")
            }
        }
    }
    
    fun loadReceipts() {
        viewModelScope.launch {
            try {
                val userAddress = ethereum.selectedAddress ?: return@launch
                
                val result = hederaService.getReceipts(userAddress)
                
                if (result.isSuccess) {
                    _receipts.value = result.getOrNull() ?: emptyList()
                    Log.d("SwapViewModel", "Receipts loaded: ${_receipts.value.size}")
                } else {
                    Log.e("SwapViewModel", "Failed to load receipts: ${result.exceptionOrNull()}")
                }
            } catch (e: Exception) {
                Log.e("SwapViewModel", "Error loading receipts: ${e.message}")
            }
        }
    }
    
    fun clearError() {
        _error.value = null
    }
    
    private fun formatBalance(balanceWei: String): String {
        return try {
            val balanceBigInt = BigInteger(balanceWei)
            val divisor = BigInteger.TEN.pow(18)
            val quotient = balanceBigInt.divide(divisor)
            val remainder = balanceBigInt.remainder(divisor)
            val remainderDouble = remainder.toDouble() / divisor.toDouble()
            val totalBalance = quotient.toDouble() + remainderDouble
            String.format("%.6f", totalBalance)
        } catch (e: Exception) {
            Log.e("SwapViewModel", "Error formatting balance: ${e.message}")
            "0.000000"
        }
    }
    
    private fun checkBalanceSufficiency(amount: String) {
        if (amount.isEmpty() || _userBalance.value == null) {
            _isBalanceSufficient.value = false
            return
        }
        
        try {
            val requestedAmount = amount.toDouble()
            val userBalanceAmount = _userBalance.value?.toDouble() ?: 0.0
            _isBalanceSufficient.value = userBalanceAmount >= requestedAmount
        } catch (e: NumberFormatException) {
            _isBalanceSufficient.value = false
        }
    }
    
    fun getUserBalance() {
        viewModelScope.launch {
            try {
                val userAddress = ethereum.selectedAddress
                if (userAddress.isNullOrEmpty()) {
                    _error.value = "Please connect your wallet first"
                    return@launch
                }
                
                val fromToken = _selectedFromToken.value ?: return@launch
                
                if (fromToken.address == TokenAddresses.ETH) {
                    // Get ETH balance
                    ethereum.getEthBalance(userAddress, "latest") { result ->
                        when (result) {
                            is Result.Success.Item -> {
                                val balanceWei = result.value
                                val balanceEth = formatBalance(balanceWei)
                                _userBalance.value = balanceEth
                                checkBalanceSufficiency(_swapAmount.value)
                            }
                            is Result.Success.ItemMap -> {
                                val balanceWei = result.value["balance"]?.toString() ?: "0"
                                val balanceEth = balanceWei.toDouble() / Math.pow(10.0, 18.0)
                                _userBalance.value = balanceEth.toString()
                                checkBalanceSufficiency(_swapAmount.value)
                            }
                            is Result.Success.Items -> {
                                val balanceWei = result.value.firstOrNull()?.toString() ?: "0"
                                val balanceEth = balanceWei.toDouble() / Math.pow(10.0, 18.0)
                                _userBalance.value = balanceEth.toString()
                                checkBalanceSufficiency(_swapAmount.value)
                            }
                            is Result.Error -> {
                                Log.e("SwapViewModel", "Error getting balance: ${result.error.message}")
                                _error.value = "Error getting balance: ${result.error.message}"
                            }
                        }
                    }
                } else {
                    // For ERC20 tokens, we would need to call the token contract
                    // For now, we'll assume sufficient balance for ERC20 tokens
                    _userBalance.value = "1000.0" // Placeholder
                    checkBalanceSufficiency(_swapAmount.value)
                }
            } catch (e: Exception) {
                Log.e("SwapViewModel", "Error getting user balance: ${e.message}")
                _error.value = "Error getting balance: ${e.message}"
            }
        }
    }
    
    fun checkWalletConnection() {
        viewModelScope.launch {
            try {
                val address = ethereum.selectedAddress
                Log.d("SwapViewModel", "Checking wallet connection...")
                Log.d("SwapViewModel", "Current address: $address")
                
                if (address.isNullOrEmpty()) {
                    Log.d("SwapViewModel", "No wallet address found, attempting to connect...")
                    connectWallet()
                } else {
                    Log.d("SwapViewModel", "Wallet is connected: $address")
                    _error.value = null
                    getUserBalance() // Get balance when wallet is connected
                }
            } catch (e: Exception) {
                Log.e("SwapViewModel", "Error checking wallet connection: ${e.message}")
                _error.value = "Error checking wallet connection: ${e.message}"
            }
        }
    }
    
    private fun connectWallet() {
        ethereum.connect { result ->
            when (result) {
                is Result.Success.Item -> {
                    Log.d("SwapViewModel", "Wallet connected successfully: ${result.value}")
                    _error.value = null
                }
                is Result.Success.ItemMap -> {
                    Log.d("SwapViewModel", "Wallet connected successfully (ItemMap): ${result.value}")
                    _error.value = null
                }
                is Result.Success.Items -> {
                    Log.d("SwapViewModel", "Wallet connected successfully (Items): ${result.value}")
                    _error.value = null
                }
                is Result.Error -> {
                    Log.e("SwapViewModel", "Failed to connect wallet: ${result.error.message}")
                    _error.value = "Failed to connect wallet: ${result.error.message}"
                }
            }
        }
    }
}

sealed class SwapState {
    object Idle : SwapState()
    object LoadingQuote : SwapState()
    object QuoteReady : SwapState()
    object Approving : SwapState()
    object Approved : SwapState()
    object Swapping : SwapState()
    object SwapCompleted : SwapState()
    object CreatingIdentity : SwapState()
    object IdentityCreated : SwapState()
    object ReceiptLogged : SwapState()
    object Error : SwapState()
}

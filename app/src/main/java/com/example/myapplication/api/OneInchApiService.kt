package com.example.myapplication.api

import retrofit2.Response
import retrofit2.http.*

interface OneInchApiService {
    
    @GET("fusion-plus/quoter/v1.1/quote/receive")
    suspend fun getQuote(
        @Query("srcChain") srcChain: Int,
        @Query("dstChain") dstChain: Int,
        @Query("srcTokenAddress") srcTokenAddress: String,
        @Query("dstTokenAddress") dstTokenAddress: String,
        @Query("amount") amount: String,
        @Query("walletAddress") walletAddress: String,
        @Query("enableEstimate") enableEstimate: Boolean = false,
        @Query("fee") fee: Int = 0
    ): Response<QuoteResponse>
    
    @GET("v6.0/{chainId}/approve/transaction")
    suspend fun getApproveTransaction(
        @Path("chainId") chainId: Int,
        @Query("tokenAddress") tokenAddress: String,
        @Query("amount") amount: String
    ): Response<ApproveTransactionResponse>
    
    @GET("swap/v6.1/{chain}/swap")
    suspend fun getSwapTransaction(
        @Path("chain") chain: Int,
        @Query("src") src: String,
        @Query("dst") dst: String,
        @Query("amount") amount: String,
        @Query("from") from: String,
        @Query("slippage") slippage: Double = 1.0,
        @Query("protocols") protocols: String = "",
        @Query("fee") fee: Double = 0.0,
        @Query("gasPrice") gasPrice: String = "",
        @Query("complexityLevel") complexityLevel: Int = 0,
        @Query("parts") parts: Int = 0,
        @Query("mainRouteParts") mainRouteParts: Int = 0,
        @Query("gasLimit") gasLimit: Int = 200000, // Set minimum required gas limit
        @Query("includeTokensInfo") includeTokensInfo: Boolean = true,
        @Query("includeProtocols") includeProtocols: Boolean = true,
        @Query("includeGas") includeGas: Boolean = true,
        @Query("connectorTokens") connectorTokens: String = "",
        @Query("excludedProtocols") excludedProtocols: String = ""
    ): Response<SwapTransactionResponse>
    
    @GET("v6.0/{chainId}/tokens")
    suspend fun getTokens(
        @Path("chainId") chainId: Int
    ): Response<TokensResponse>
}

data class QuoteResponse(
    val quoteId: Any?,
    val srcTokenAmount: String,
    val dstTokenAmount: String,
    val presets: QuotePresets,
    val srcEscrowFactory: String,
    val dstEscrowFactory: String,
    val whitelist: List<String>,
    val timeLocks: TimeLocks,
    val recommendedPreset: String,
    val prices: PairCurrency,
    val volume: PairCurrency
)

data class TokenInfo(
    val address: String,
    val symbol: String,
    val name: String,
    val decimals: Int,
    val logoURI: String,
    val domainVersion: String? = null,
    val eip2612: Boolean? = null,
    val isFoT: Boolean? = null,
    val tags: List<String>? = null
)

data class TokenSwaps(
    val token: String,
    val hops: List<TokenHop>
)

data class TokenHop(
    val part: Double,
    val dst: String,
    val fromTokenId: Int,
    val toTokenId: Int,
    val protocols: List<SelectedLiquiditySource>
)

data class SelectedLiquiditySource(
    val name: String,
    val part: Double,
    val gas: Int? = null
)

data class QuotePresets(
    val fast: Preset,
    val medium: Preset,
    val slow: Preset,
    val custom: Preset?
)

data class Preset(
    val auctionDuration: Int,
    val startAuctionIn: Int,
    val initialRateBump: Int,
    val auctionStartAmount: String,
    val startAmount: String,
    val auctionEndAmount: String,
    val exclusiveResolver: Any?,
    val costInDstToken: String,
    val points: List<AuctionPoint>,
    val allowPartialFills: Boolean,
    val allowMultipleFills: Boolean,
    val gasCost: GasCostConfig,
    val secretsCount: Int
)

data class AuctionPoint(
    val delay: Int,
    val coefficient: Int
)

data class GasCostConfig(
    val gasBumpEstimate: Int,
    val gasPriceEstimate: String
)

data class TimeLocks(
    val srcWithdrawal: Int,
    val srcPublicWithdrawal: Int,
    val srcCancellation: Int,
    val srcPublicCancellation: Int,
    val dstWithdrawal: Int,
    val dstPublicWithdrawal: Int,
    val dstCancellation: Int,
    val srcSafetyDeposit: String,
    val dstSafetyDeposit: String
)

data class PairCurrency(
    val usd: TokenPair
)

data class TokenPair(
    val srcToken: String,
    val dstToken: String
)

data class ApproveTransactionResponse(
    val data: String,
    val to: String,
    val value: String,
    val gas: String,
    val gasPrice: String
)

data class SwapTransactionResponse(
    val srcToken: TokenInfo,
    val dstToken: TokenInfo,
    val dstAmount: String,
    val srcAmount: String,
    val protocols: List<TokenSwaps>,
    val tx: TransactionData
)

data class TransactionData(
    val from: String,
    val to: String,
    val data: String,
    val value: String,
    val gas: String,
    val gasPrice: String
)

data class Token(
    val symbol: String,
    val name: String,
    val address: String,
    val decimals: Int,
    val logoURI: String? = null
)

data class Protocol(
    val name: String,
    val part: Double,
    val fromTokenAddress: String,
    val toTokenAddress: String
)

data class TokensResponse(
    val tokens: Map<String, Token>
)

// Common token addresses (Ethereum mainnet)
object TokenAddresses {
    const val ETH = "0xeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeee"
    const val USDC = "0xA0b86991c6218b36c1d19D4a2e9Eb0cE3606eB48" // USDC on Ethereum mainnet
    const val USDT = "0xdAC17F958D2ee523a2206206994597C13D831ec7" // USDT on Ethereum mainnet
    const val DAI = "0x6B175474E89094C44Da98b954EedeAC495271d0F" // DAI on Ethereum mainnet
    const val WETH = "0xC02aaA39b223FE8D0A0e5C4F27eAD9083C756Cc2" // WETH on Ethereum mainnet
}

// Polygon mainnet token addresses for destination chain
object PolygonTokenAddresses {
    const val USDC = "0x2791Bca1f2de4661ED88A30C99A7a9449Aa84174" // USDC on Polygon mainnet
    const val USDT = "0xc2132D05D31c914a87C6611C10748AEb04B58e8F" // USDT on Polygon mainnet
    const val DAI = "0x8f3Cf7ad23Cd3CaDbD9735AFf958023239c6A063" // DAI on Polygon mainnet
    const val WETH = "0x7ceB23fD6bC0adD59E62ac25578270cFf1b9f619" // WETH on Polygon mainnet
}

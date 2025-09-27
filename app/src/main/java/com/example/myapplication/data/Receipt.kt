package com.example.myapplication.data

data class Receipt(
    val ensName: String,
    val swapDetails: String,
    val timestamp: Long,
    val receiptHash: String
)

data class UserIdentity(
    val ensName: String,
    val did: String,
    val wallet: String,
    val reputationScore: Long
)

data class SwapDetails(
    val fromToken: String,
    val toToken: String,
    val fromAmount: String,
    val toAmount: String,
    val transactionHash: String,
    val timestamp: Long
)

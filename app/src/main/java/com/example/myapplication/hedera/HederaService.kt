package com.example.myapplication.hedera

import android.util.Log
import com.example.myapplication.data.Receipt
import com.example.myapplication.data.UserIdentity
import org.web3j.abi.FunctionEncoder
import org.web3j.abi.FunctionReturnDecoder
import org.web3j.abi.TypeReference
import org.web3j.abi.datatypes.Address
import org.web3j.abi.datatypes.Function
import org.web3j.abi.datatypes.Type
import org.web3j.abi.datatypes.Utf8String
import org.web3j.abi.datatypes.generated.Uint256
import org.web3j.abi.datatypes.generated.Bytes32
import org.web3j.crypto.Credentials
import org.web3j.protocol.Web3j
import org.web3j.protocol.core.DefaultBlockParameterName
import org.web3j.protocol.core.methods.request.Transaction
import org.web3j.protocol.core.methods.response.EthCall
import org.web3j.protocol.core.methods.response.EthSendTransaction
import org.web3j.protocol.http.HttpService
import org.web3j.tx.RawTransactionManager
import org.web3j.tx.gas.DefaultGasProvider
import java.math.BigInteger

class HederaService(
    private val hederaRpcUrl: String,
    private val contractAddress: String,
    private val privateKey: String
) {
    
    private val web3j: Web3j
    private val credentials: Credentials
    private val transactionManager: RawTransactionManager
    
    init {
        web3j = Web3j.build(HttpService(hederaRpcUrl))
        credentials = Credentials.create(privateKey)
        transactionManager = RawTransactionManager(web3j, credentials, 1) // Chain ID 1 for Hedera
    }
    
    // Create identity on Hedera
    suspend fun createIdentity(ensName: String, did: String): Result<String> {
        return try {
            val function = Function(
                "createIdentity",
                listOf(Utf8String(ensName), Utf8String(did)),
                emptyList()
            )
            
            val encodedFunction = FunctionEncoder.encode(function)
            val transactionHash = transactionManager.sendTransaction(
                DefaultGasProvider.GAS_LIMIT,
                DefaultGasProvider.GAS_PRICE,
                contractAddress,
                encodedFunction,
                BigInteger.ZERO
            ).transactionHash
            
            Log.d("HederaService", "Identity created: $transactionHash")
            Result.success(transactionHash)
        } catch (e: Exception) {
            Log.e("HederaService", "Error creating identity: ${e.message}")
            Result.failure(e)
        }
    }
    
    // Log receipt on Hedera
    suspend fun logReceipt(
        userAddress: String,
        ensName: String,
        swapDetails: String,
        timestamp: Long
    ): Result<String> {
        return try {
            val function = Function(
                "logReceipt",
                listOf(
                    Address(userAddress),
                    Utf8String(ensName),
                    Utf8String(swapDetails),
                    Uint256(BigInteger.valueOf(timestamp))
                ),
                emptyList()
            )
            
            val encodedFunction = FunctionEncoder.encode(function)
            val transactionHash = transactionManager.sendTransaction(
                DefaultGasProvider.GAS_LIMIT,
                DefaultGasProvider.GAS_PRICE,
                contractAddress,
                encodedFunction,
                BigInteger.ZERO
            ).transactionHash
            
            Log.d("HederaService", "Receipt logged: $transactionHash")
            Result.success(transactionHash)
        } catch (e: Exception) {
            Log.e("HederaService", "Error logging receipt: ${e.message}")
            Result.failure(e)
        }
    }
    
    // Get user identity
    suspend fun getIdentity(userAddress: String): Result<UserIdentity?> {
        return try {
            val function = Function(
                "getIdentity",
                listOf(Address(userAddress)),
                listOf(
                    TypeReference.create(Utf8String::class.java),
                    TypeReference.create(Utf8String::class.java),
                    TypeReference.create(Address::class.java),
                    TypeReference.create(Uint256::class.java)
                )
            )
            
            val encodedFunction = FunctionEncoder.encode(function)
            val response: EthCall = web3j.ethCall(
                Transaction.createEthCallTransaction(null, contractAddress, encodedFunction),
                DefaultBlockParameterName.LATEST
            ).send()
            
            if (response.hasError()) {
                Log.e("HederaService", "Error calling getIdentity: ${response.error.message}")
                return Result.failure(Exception(response.error.message))
            }
            
            val result = FunctionReturnDecoder.decode(
                response.value,
                function.outputParameters
            )
            
            if (result.isEmpty()) {
                return Result.success(null)
            }
            
            val ensName = result[0].value.toString()
            val did = result[1].value.toString()
            val wallet = result[2].value.toString()
            val reputationScore = (result[3].value as BigInteger).toLong()
            
            val identity = UserIdentity(
                ensName = ensName,
                did = did,
                wallet = wallet,
                reputationScore = reputationScore
            )
            
            Log.d("HederaService", "Identity retrieved: $identity")
            Result.success(identity)
        } catch (e: Exception) {
            Log.e("HederaService", "Error getting identity: ${e.message}")
            Result.failure(e)
        }
    }
    
    // Get user receipts
    suspend fun getReceipts(userAddress: String): Result<List<Receipt>> {
        return try {
            val function = Function(
                "getReceipts",
                listOf(Address(userAddress)),
                listOf(
                    TypeReference.create(Utf8String::class.java),
                    TypeReference.create(Utf8String::class.java),
                    TypeReference.create(Uint256::class.java),
                    TypeReference.create(Bytes32::class.java)
                )
            )
            
            val encodedFunction = FunctionEncoder.encode(function)
            val response: EthCall = web3j.ethCall(
                Transaction.createEthCallTransaction(null, contractAddress, encodedFunction),
                DefaultBlockParameterName.LATEST
            ).send()
            
            if (response.hasError()) {
                Log.e("HederaService", "Error calling getReceipts: ${response.error.message}")
                return Result.failure(Exception(response.error.message))
            }
            
            val result = FunctionReturnDecoder.decode(
                response.value,
                function.outputParameters
            )
            
            // Parse receipts from the result
            val receipts = mutableListOf<Receipt>()
            // Note: This is a simplified parsing. In reality, you'd need to handle
            // the array structure returned by the smart contract
            
            Log.d("HederaService", "Receipts retrieved: ${receipts.size}")
            Result.success(receipts)
        } catch (e: Exception) {
            Log.e("HederaService", "Error getting receipts: ${e.message}")
            Result.failure(e)
        }
    }
    
    // Get reputation score
    suspend fun getReputationScore(userAddress: String): Result<Long> {
        return try {
            val function = Function(
                "getReputationScore",
                listOf(Address(userAddress)),
                listOf(TypeReference.create(Uint256::class.java))
            )
            
            val encodedFunction = FunctionEncoder.encode(function)
            val response: EthCall = web3j.ethCall(
                Transaction.createEthCallTransaction(null, contractAddress, encodedFunction),
                DefaultBlockParameterName.LATEST
            ).send()
            
            if (response.hasError()) {
                Log.e("HederaService", "Error calling getReputationScore: ${response.error.message}")
                return Result.failure(Exception(response.error.message))
            }
            
            val result = FunctionReturnDecoder.decode(
                response.value,
                function.outputParameters
            )
            
            val score = (result[0].value as BigInteger).toLong()
            Log.d("HederaService", "Reputation score: $score")
            Result.success(score)
        } catch (e: Exception) {
            Log.e("HederaService", "Error getting reputation score: ${e.message}")
            Result.failure(e)
        }
    }
}

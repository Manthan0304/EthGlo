package com.example.myapplication

import android.util.Log

object ConfigChecker {
    
    fun checkConfiguration(): List<String> {
        val issues = mutableListOf<String>()
        
        // Check if required values are still placeholders
        if (isPlaceholder("YOUR_HEDERA_RPC_URL")) {
            issues.add("Hedera RPC URL not configured")
        }
        
        if (isPlaceholder("YOUR_CONTRACT_ADDRESS")) {
            issues.add("Contract address not configured")
        }
        
        if (isPlaceholder("YOUR_PRIVATE_KEY")) {
            issues.add("Private key not configured")
        }
        
        if (isPlaceholder("YOUR_INFURA_API_KEY")) {
            issues.add("Infura API key not configured")
        }
        
        if (issues.isNotEmpty()) {
            Log.w("ConfigChecker", "Configuration issues found: $issues")
        }
        
        return issues
    }
    
    private fun isPlaceholder(value: String): Boolean {
        return value.startsWith("YOUR_") || value.isEmpty()
    }
}

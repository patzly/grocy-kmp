package com.patrickzedler.grocy.core.network

// Browsers choose the key exchange themselves and tell nobody
actual suspend fun postQuantumSupport(): PostQuantumSupport = PostQuantumSupport.UNSUPPORTED

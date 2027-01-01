package com.chao.mandarin.core.security

interface CryptoEngine {
    fun encrypt(plainText: String): String
    fun decrypt(cipherText: String): String
}

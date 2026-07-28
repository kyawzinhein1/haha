package com.example.data.model

data class CurrencyItem(
    val code: String,       // e.g. "MMK", "USD", "EUR", "SGD", "THB", "JPY", "GBP", "KRW"
    val name: String,       // e.g. "Myanmar Kyat", "US Dollar"
    val symbol: String,     // e.g. "Ks", "$", "€", "S$", "฿", "¥", "£", "₩"
    var rateToUsd: Double   // Rate relative to 1 USD (e.g. USD=1.0, MMK=3250.0)
) {
    companion object {
        val DEFAULT_CURRENCIES = listOf(
            CurrencyItem("MMK", "Myanmar Kyat", "Ks", 3250.0),
            CurrencyItem("USD", "US Dollar", "$", 1.0),
            CurrencyItem("EUR", "Euro", "€", 0.92),
            CurrencyItem("SGD", "Singapore Dollar", "S$", 1.34),
            CurrencyItem("THB", "Thai Baht", "฿", 36.5),
            CurrencyItem("JPY", "Japanese Yen", "¥", 155.0),
            CurrencyItem("GBP", "British Pound", "£", 0.78),
            CurrencyItem("KRW", "South Korean Won", "₩", 1380.0)
        )

        fun convert(amount: Double, fromCurrency: String, toCurrency: String, rates: Map<String, Double>): Double {
            if (fromCurrency == toCurrency) return amount
            val fromRate = rates[fromCurrency] ?: (DEFAULT_CURRENCIES.find { it.code == fromCurrency }?.rateToUsd ?: 1.0)
            val toRate = rates[toCurrency] ?: (DEFAULT_CURRENCIES.find { it.code == toCurrency }?.rateToUsd ?: 1.0)
            
            // Amount in USD = amount / fromRate
            val amountInUsd = amount / fromRate
            // Amount in target = amountInUsd * toRate
            return amountInUsd * toRate
        }
    }
}

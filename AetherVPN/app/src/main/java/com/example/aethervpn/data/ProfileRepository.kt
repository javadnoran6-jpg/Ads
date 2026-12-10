package com.example.aethervpn.data

data class VpnProfile(
    val id: String,
    val name: String,
    val location: String,
    val endpoint: String,
    val premium: Boolean = false,
)

object ProfileRepository {
    // Replace these with your real Aether servers before release.
    // "sim-fail" is a diagnostics profile for testing the error UI. Remove it for release.
    val profiles: List<VpnProfile> = listOf(
        VpnProfile("auto", "Aether Auto", "Fastest available", "auto.aether.example:443"),
        VpnProfile("eu-west", "Frankfurt", "Germany · Low latency", "eu-west.aether.example:443"),
        VpnProfile("asia-se", "Singapore", "Southeast Asia", "asia-se.aether.example:443"),
        VpnProfile("us-east", "New York", "United States", "us-east.aether.example:443"),
        VpnProfile("tokyo-ultra", "Tokyo Ultra", "Japan · Premium", "jp-ultra.aether.example:443", premium = true),
        VpnProfile("sim-fail", "Diagnostics", "Simulated failure test", "fail.aether.example:443"),
    )
}

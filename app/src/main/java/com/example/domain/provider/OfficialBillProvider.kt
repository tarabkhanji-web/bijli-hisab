package com.example.domain.provider

import com.example.domain.tariff.DiscoCompany

/**
 * Modular provider abstraction for Pakistani electricity distribution companies (DISCOs).
 * Designed so authorized REST API adapters can be plugged in later without changing UI code
 * and without scraping or bypassing official provider security/CAPTCHA gates.
 */
interface OfficialBillProvider {
    val providerId: String
    val displayName: String
    val supportedDiscos: Set<DiscoCompany>
    val hasDirectJsonApi: Boolean
    val supportsCnicDiscoveryApi: Boolean

    fun buildOfficialPortalDescriptor(
        disco: DiscoCompany,
        referenceNumber: String,
        customerId: String = "",
        timestampMillis: Long = System.currentTimeMillis()
    ): OfficialPortalDescriptor
}

data class OfficialPortalDescriptor(
    val disco: DiscoCompany,
    val providerName: String,
    val portalUrl: String,
    val sourceAttribution: String,
    val retrievedAtMillis: Long,
    val isAuthorizedApiAvailable: Boolean,
    val supportsPrintAndPdfSave: Boolean
)

class PitcWebPortalProvider : OfficialBillProvider {
    override val providerId: String = "pitc_official_portal"
    override val displayName: String = "PITC Official Bill Web Portal"
    override val supportedDiscos: Set<DiscoCompany> = setOf(
        DiscoCompany.LESCO,
        DiscoCompany.MEPCO,
        DiscoCompany.IESCO,
        DiscoCompany.FESCO,
        DiscoCompany.GEPCO,
        DiscoCompany.PESCO,
        DiscoCompany.HESCO,
        DiscoCompany.SEPCO,
        DiscoCompany.QESCO
    )
    override val hasDirectJsonApi: Boolean = false
    override val supportsCnicDiscoveryApi: Boolean = false

    override fun buildOfficialPortalDescriptor(
        disco: DiscoCompany,
        referenceNumber: String,
        customerId: String,
        timestampMillis: Long
    ): OfficialPortalDescriptor {
        val cleanDigits = referenceNumber.filter { it.isDigit() }
        return OfficialPortalDescriptor(
            disco = disco,
            providerName = "${disco.code} ($displayName)",
            portalUrl = disco.billUrlBuilder(cleanDigits),
            sourceAttribution = "Authorized Official DISCO Web Portal (HTTPS)",
            retrievedAtMillis = timestampMillis,
            isAuthorizedApiAvailable = false,
            supportsPrintAndPdfSave = true
        )
    }
}

class KeWebPortalProvider : OfficialBillProvider {
    override val providerId: String = "ke_official_portal"
    override val displayName: String = "K-Electric Official Customer Portal"
    override val supportedDiscos: Set<DiscoCompany> = setOf(DiscoCompany.KE)
    override val hasDirectJsonApi: Boolean = false
    override val supportsCnicDiscoveryApi: Boolean = false

    override fun buildOfficialPortalDescriptor(
        disco: DiscoCompany,
        referenceNumber: String,
        customerId: String,
        timestampMillis: Long
    ): OfficialPortalDescriptor {
        return OfficialPortalDescriptor(
            disco = DiscoCompany.KE,
            providerName = "KE ($displayName)",
            portalUrl = DiscoCompany.KE.officialBillUrl,
            sourceAttribution = "Authorized K-Electric Web Portal (HTTPS)",
            retrievedAtMillis = timestampMillis,
            isAuthorizedApiAvailable = false,
            supportsPrintAndPdfSave = true
        )
    }
}

object OfficialBillProviderRegistry {
    private val providers: List<OfficialBillProvider> = listOf(
        PitcWebPortalProvider(),
        KeWebPortalProvider()
    )

    fun resolve(disco: DiscoCompany): OfficialBillProvider =
        providers.firstOrNull { disco in it.supportedDiscos } ?: providers.first()
}

package com.hryhorii.reconapp.vin

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path

data class VinLookupResult(
    val make: String?,
    val model: String?,
    val year: Int?,
    val source: String
)

/**
 * vindecoder.eu free tier: ~20 free lookups, no signup for basic decode.
 * Good enough to bootstrap make/model most of the time for European VINs;
 * NOT reliable enough to trust blindly — the Add Car screen always shows
 * the result as an editable suggestion, never auto-locks the field.
 *
 * Replace API_KEY with a real key from https://vindecoder.eu/api/ if you
 * outgrow the free quota. Until then this call may fail (429/401) — that's
 * expected and handled by falling back to manual entry.
 */
private interface VinDecoderEuApi {
    @GET("v3/{apiKey}/decode/{vin}.json")
    suspend fun decode(@Path("apiKey") apiKey: String, @Path("vin") vin: String): VinDecoderEuResponse
}

private data class VinDecoderEuResponse(
    val decode: List<VinDecoderEuField>?
)

private data class VinDecoderEuField(
    val label: String?,
    val value: String?
)

class VinLookupService(private val apiKey: String = "DEMO_KEY") {

    private val api: VinDecoderEuApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.vindecoder.eu/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(VinDecoderEuApi::class.java)
    }

    /**
     * Returns null (never throws to the caller) if the network call fails —
     * no internet, no quota left, VIN not found, whatever. The app must
     * always work with the user just typing make/model in by hand.
     */
    suspend fun lookup(vin: String): VinLookupResult? = try {
        val response = api.decode(apiKey, vin)
        val fields = response.decode.orEmpty().associateBy { it.label?.lowercase().orEmpty() }
        VinLookupResult(
            make = fields["make"]?.value,
            model = fields["model"]?.value,
            year = fields["model year"]?.value?.toIntOrNull(),
            source = "vindecoder.eu"
        )
    } catch (e: Exception) {
        null
    }
}

package com.wideias.sociotorcedor.data.remote

import retrofit2.http.GET
import retrofit2.http.Body
import retrofit2.http.POST

interface ApiService {
    @GET("endpoints/planos.php")
    suspend fun getPlanos(): List<PlanoResponse>

    @POST("endpoints/assinaturas.php")
    suspend fun assinar(@Body body: AssinaturaRequest): AssinaturaResponse
}
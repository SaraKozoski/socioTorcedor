package com.wideias.sociotorcedor.data.remote

import retrofit2.http.GET

interface ApiService {
    @GET("endpoints/planos.php")
    suspend fun getPlanos(): List<PlanoResponse>
}
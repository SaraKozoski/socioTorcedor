package com.wideias.sociotorcedor.data.remote
import com.google.gson.annotations.SerializedName


data class DiferencialResponse(
    val titulo:String,
    val descricao: String,
)

data class PlanoResponse(
    val id: Int,
    val tipo: String,
    val nome: String,
    val cor: String,
    val preco: String,
    val parcelas: String,
    val especificacoes: String,
    val diferenciais: List<DiferencialResponse>
)

data class AssinaturaRequest(
    @SerializedName("usuario_id") val usuarioId: Int,
    @SerializedName("plano_tipo") val planoTipo: String
)

data class AssinaturaResponse(
    val message: String,
    val id: Int
)
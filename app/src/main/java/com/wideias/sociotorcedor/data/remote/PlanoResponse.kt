package com.wideias.sociotorcedor.data.remote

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


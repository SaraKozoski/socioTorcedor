package com.wideias.sociotorcedor.ui.historico

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.wideias.sociotorcedor.ui.alimentacao.ItemCarrinho
import com.wideias.sociotorcedor.ui.alimentacao.produtosAlimentacaoMock
import java.util.UUID

enum class TipoHistorico { COMPRA, RESGATE }

/** Item salvo no histórico, com o necessário para remontar o ItemCarrinho ao repetir o pedido. */
data class ItemHistorico(
    val produtoId: String,
    val nome: String,
    val precoTotal: Double,
    val ingredientesIds: List<Int> = emptyList(),
    val adicionaisIds: List<Int> = emptyList(),
    val observacao: String = ""
)

data class RegistroHistorico(
    val id: String = UUID.randomUUID().toString(),
    val tipo: TipoHistorico,
    val dataMillis: Long = System.currentTimeMillis(),
    val itens: List<ItemHistorico>,
    val total: Double = 0.0,
    val pontos: Int = 0,
    val codigo: String? = null
)

/**
 * Histórico local de compras da lanchonete e resgates com pontos.
 * A API ainda não expõe esses dados; quando expuser, troque a fonte aqui.
 */
object HistoricoManager {
    private const val PREFS = "historico_prefs"
    private const val MAX = 100
    private val gson = Gson()
    private val tipoLista = object : TypeToken<List<RegistroHistorico>>() {}.type

    private fun chave(usuarioId: String) = "historico_$usuarioId"

    fun listar(context: Context, usuarioId: String?): List<RegistroHistorico> {
        if (usuarioId == null) return emptyList()
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(chave(usuarioId), null) ?: return emptyList()
        return runCatching { gson.fromJson<List<RegistroHistorico>>(raw, tipoLista) }
            .getOrNull().orEmpty()
            .sortedByDescending { it.dataMillis }
    }

    private fun salvar(context: Context, usuarioId: String?, registro: RegistroHistorico) {
        if (usuarioId == null) return
        val lista = (listOf(registro) + listar(context, usuarioId)).take(MAX)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(chave(usuarioId), gson.toJson(lista)).apply()
    }

    fun registrarCompra(context: Context, usuarioId: String?, itens: List<ItemCarrinho>, total: Double, pontosGanhos: Int) {
        salvar(
            context, usuarioId,
            RegistroHistorico(
                tipo = TipoHistorico.COMPRA,
                itens = itens.map { item ->
                    ItemHistorico(
                        produtoId = item.produto.id,
                        nome = item.produto.nome,
                        precoTotal = item.precoTotal,
                        ingredientesIds = item.ingredientesInclusos.map { it.id },
                        adicionaisIds = item.adicionaisSelecionados.map { it.id },
                        observacao = item.observacao
                    )
                },
                total = total,
                pontos = pontosGanhos
            )
        )
    }

    fun registrarResgate(context: Context, usuarioId: String?, produtoId: String, nomeProduto: String, pontos: Int, codigo: String) {
        salvar(
            context, usuarioId,
            RegistroHistorico(
                tipo = TipoHistorico.RESGATE,
                itens = listOf(ItemHistorico(produtoId = produtoId, nome = nomeProduto, precoTotal = 0.0)),
                pontos = pontos,
                codigo = codigo
            )
        )
    }

    /** Remonta os itens do carrinho a partir de uma compra antiga. Produtos que saíram do cardápio são ignorados. */
    fun paraItensCarrinho(registro: RegistroHistorico): List<ItemCarrinho> =
        registro.itens.mapNotNull { h ->
            val produto = produtosAlimentacaoMock.find { it.id == h.produtoId } ?: return@mapNotNull null
            val adicionais = produto.adicionais
                .filter { it.id in h.adicionaisIds }
                .map { it.copy(selecionado = true) }
            ItemCarrinho(
                id = UUID.randomUUID().toString(),
                produto = produto,
                ingredientesInclusos = produto.ingredientes.filter { it.id in h.ingredientesIds },
                adicionaisSelecionados = adicionais,
                observacao = h.observacao,
                precoTotal = produto.preco + adicionais.sumOf { it.preco }
            )
        }
}

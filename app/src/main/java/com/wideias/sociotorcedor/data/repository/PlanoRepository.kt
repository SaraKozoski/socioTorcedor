package com.wideias.sociotorcedor.data.repository

import com.wideias.sociotorcedor.data.remote.PlanoResponse
import com.wideias.sociotorcedor.data.remote.RetrofitClient
import com.wideias.sociotorcedor.ui.planos.PlanoInfo
import com.wideias.sociotorcedor.ui.planos.TipoPlano
import com.wideias.sociotorcedor.ui.theme.AppColors
import com.wideias.sociotorcedor.data.remote.AssinaturaResponse
import com.wideias.sociotorcedor.data.remote.AssinaturaRequest
class PlanoRepository {

    suspend fun assinar(usuarioId: Int, tipo: TipoPlano): AssinaturaResponse =
        RetrofitClient.api.assinar(AssinaturaRequest(usuarioId, tipo.name))
    suspend fun getPlanos(): List<PlanoInfo> =
        RetrofitClient.api.getPlanos().map { it.toPlanoInfo() }

    private fun PlanoResponse.toPlanoInfo(): PlanoInfo{
        val tipoPlano = TipoPlano.valueOf(tipo.uppercase())
        return PlanoInfo(
            tipo = tipoPlano,
            nome = nome,
            cor = when (tipoPlano) {
                TipoPlano.RED -> AppColors.tierRed
                TipoPlano.BLACK -> AppColors.tierBlack
                TipoPlano.GOLD -> AppColors.tierGold
            },
            preco = preco,
            parcelas = parcelas,
            especificacoes = especificacoes,
            diferenciais = diferenciais.map{ it.titulo to it.descricao }
        )
    }
}
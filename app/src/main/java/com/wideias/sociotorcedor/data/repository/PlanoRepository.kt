package com.wideias.sociotorcedor.data.repository

import com.wideias.sociotorcedor.data.api.PlanoDto
import com.wideias.sociotorcedor.data.api.RetrofitClient
import com.wideias.sociotorcedor.data.api.apiCall
import com.wideias.sociotorcedor.ui.planos.PlanoInfo
import com.wideias.sociotorcedor.ui.planos.TipoPlano
import com.wideias.sociotorcedor.ui.theme.AppColors

/**
 * Lê os planos da sociotorcedor-api (planos.php).
 * A assinatura é feita pelo UserViewModel.assinarPlano(), que usa o token do usuário logado.
 */
class PlanoRepository {

    suspend fun getPlanos(): Result<List<PlanoInfo>> =
        apiCall { RetrofitClient.api.planos().mapNotNull { it.toPlanoInfo() } }

    private fun PlanoDto.toPlanoInfo(): PlanoInfo? {
        val tipoPlano = runCatching { TipoPlano.valueOf(tipo.uppercase()) }.getOrNull() ?: return null
        val cor = when (tipoPlano) {
            TipoPlano.RED    -> AppColors.tierRed
            TipoPlano.BLACK  -> AppColors.tierBlack
            TipoPlano.GOLD   -> AppColors.tierGold
            TipoPlano.NENHUM -> return null
        }
        return PlanoInfo(
            tipo           = tipoPlano,
            nome           = nome,
            cor            = cor,
            preco          = preco ?: "",
            parcelas       = parcelas ?: "",
            especificacoes = especificacoes ?: "",
            diferenciais   = diferenciais.map { it.titulo to (it.descricao ?: "") }
        )
    }
}

package com.wideias.sociotorcedor.ui.planos

import androidx.compose.ui.graphics.Color
import com.wideias.sociotorcedor.ui.theme.AppColors
import com.wideias.sociotorcedor.ui.theme.ClubConfig
import com.wideias.sociotorcedor.data.repository.PlanoRepository
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import com.wideias.sociotorcedor.viewmodel.UserViewModel

enum class TipoPlano { RED, GOLD, BLACK, NENHUM }

data class PlanoInfo(
    val tipo          : TipoPlano,
    val nome          : String,
    val cor           : Color,
    val preco         : String,
    val parcelas      : String,
    val especificacoes: String,
    val diferenciais  : List<Pair<String, String>>
)

sealed interface AssinaturaState {
    object Parado : AssinaturaState
    object Carregando : AssinaturaState
    data class Sucesso(val mensagem: String) : AssinaturaState
    data class Erro(val mensagem: String) : AssinaturaState
}
class PlanosViewModel(
    private val repository: PlanoRepository = PlanoRepository()
) : ViewModel() {

    private val _state = MutableStateFlow(PlanosUiState())
    val state: StateFlow<PlanosUiState> = _state.asStateFlow()

    init { carregarPlanos() }

    fun carregarPlanos() {
        viewModelScope.launch {
            _state.value = PlanosUiState(carregando = true)
            _state.value = repository.getPlanos().fold(
                onSuccess = { PlanosUiState(planos = it, carregando = false) },
                onFailure = { PlanosUiState(carregando = false, erro = it.message ?: "Erro ao carregar planos") }
            )
        }
    }
    private val _assinatura = MutableStateFlow<AssinaturaState>(AssinaturaState.Parado)
    val assinatura: StateFlow<AssinaturaState> = _assinatura.asStateFlow()

    /** Assina o plano no servidor (planos.php?acao=assinar) com o token do usuário logado. */
    fun assinar(userViewModel: UserViewModel, tipo: TipoPlano) {
        if (!userViewModel.estaLogado) {
            _assinatura.value = AssinaturaState.Erro("Faça login para assinar um plano")
            return
        }
        _assinatura.value = AssinaturaState.Carregando
        userViewModel.assinarPlano(tipo.name) { r ->
            _assinatura.value = r.fold(
                onSuccess = { AssinaturaState.Sucesso("Plano ${tipo.name} assinado!") },
                onFailure = { AssinaturaState.Erro(it.message ?: "Erro ao assinar") }
            )
        }
    }

    fun limparAssinatura() {
        _assinatura.value = AssinaturaState.Parado
    }


}

data class PlanosUiState(
    val planos: List<PlanoInfo> = emptyList(),
    val carregando: Boolean = true,
    val erro: String? = null
)


//
//val planosInfo = listOf(
//    PlanoInfo(
//        tipo = TipoPlano.RED,
//        nome = "RED",
//        cor  = AppColors.tierRed,
//        preco    = "119,99",
//        parcelas = "12X DE R$ 69,90",
//        especificacoes = "Tenha direito a dois ingressos para todos os jogos do ${ClubConfig.NOME_CLUBE}, " +
//            "acompanhando o time de perto em todas as competições, sem preocupação; " +
//            "Aproveite descontos e vantagens exclusivas em comércios parceiros da região, " +
//            "como restaurantes, lojas, serviços e muito mais; " +
//            "Receba um copo personalizado e exclusivo, feito especialmente para quem faz parte " +
//            "da nossa torcida oficial; Participe de ações especiais, sorteios, promoções e " +
//            "eventos voltados apenas para sócios torcedores",
//        diferenciais = listOf(
//            "Ganhe 2 copos Exclusivos"   to "Entrada exclusiva no WD",
//            "Experiências exclusivas"    to "Descontos de 5% em produtos da loja",
//            "Camiseta Oficial"           to "1 ingresso no setor de área coberta"
//        )
//    ),
//    PlanoInfo(
//        tipo = TipoPlano.GOLD,
//        nome = "GOLD",
//        cor  = AppColors.tierGold,
//        preco    = "229,99",
//        parcelas = "12X DE R$ 119,90",
//        especificacoes = "Tenha direito a quatro ingressos para todos os jogos do ${ClubConfig.NOME_CLUBE}, " +
//            "acompanhando o time de perto em todas as competições, sem preocupação; " +
//            "Aproveite descontos e vantagens exclusivas em comércios parceiros da região; " +
//            "Receba um copo personalizado e exclusivo; Participe de ações especiais, " +
//            "sorteios, promoções e eventos voltados apenas para sócios torcedores",
//        diferenciais = listOf(
//            "Ganhe 4 copos Exclusivos"   to "Entrada exclusiva no WD",
//            "Experiências exclusivas"    to "Descontos de 10% em produtos da loja",
//            "Camiseta Oficial"           to "2 ingressos no setor de área coberta"
//        )
//    ),
//    PlanoInfo(
//        tipo = TipoPlano.BLACK,
//        nome = "BLACK",
//        cor  = AppColors.tierBlack,
//        preco    = "339,99",
//        parcelas = "12X DE R$ 169,90",
//        especificacoes = "Tenha direito a seis ingressos VIP para todos os jogos do ${ClubConfig.NOME_CLUBE}, " +
//            "com acesso ao camarote exclusivo; Aproveite todos os benefícios RED e GOLD " +
//            "mais acesso ao lounge VIP; Receba kit exclusivo com camiseta, cachecol e copo " +
//            "personalizado; Participe de meet & greet com jogadores do elenco",
//        diferenciais = listOf(
//            "Kit VIP Exclusivo"          to "Acesso ao Camarote VIP",
//            "Meet & Greet jogadores"     to "Descontos de 20% na loja",
//            "6 Ingressos por jogo"       to "Estacionamento reservado"
//        )
//    )
//)
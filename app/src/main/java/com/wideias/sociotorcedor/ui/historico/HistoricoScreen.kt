package com.wideias.sociotorcedor.ui.historico

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.wideias.sociotorcedor.data.api.MeuIngressoDto
import com.wideias.sociotorcedor.data.api.RetrofitClient
import com.wideias.sociotorcedor.data.api.apiCall
import com.wideias.sociotorcedor.ui.alimentacao.CarrinhoViewModel
import com.wideias.sociotorcedor.ui.alimentacao.FluxoResgate
import com.wideias.sociotorcedor.ui.alimentacao.PedidoResgate
import com.wideias.sociotorcedor.ui.alimentacao.produtosAlimentacaoMock
import com.wideias.sociotorcedor.ui.home.HomeColors
import com.wideias.sociotorcedor.ui.theme.BebasNeue
import com.wideias.sociotorcedor.viewmodel.UserViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class FiltroHistorico(val label: String) {
    TODOS("TODOS"), COMPRAS("COMPRAS"), RESGATES("RESGATES"), INGRESSOS("INGRESSOS")
}

/** Uma linha do histórico: registro local (compra/resgate) ou ingresso vindo da API. */
private sealed class EntradaHistorico(val dataMillis: Long) {
    class Local(val registro: RegistroHistorico) : EntradaHistorico(registro.dataMillis)
    class Ingresso(val ingresso: MeuIngressoDto, data: Long) : EntradaHistorico(data)
}

private val formatoApi = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
private val formatoTela = SimpleDateFormat("dd/MM/yyyy 'às' HH:mm", Locale("pt", "BR"))

private fun parseDataApi(texto: String?): Long =
    runCatching { formatoApi.parse(texto ?: "")?.time }.getOrNull() ?: 0L

private fun dinheiro(valor: Double) = "R$ " + String.format(Locale("pt", "BR"), "%.2f", valor)

@Composable
fun HistoricoScreen(
    navController: NavController,
    carrinhoViewModel: CarrinhoViewModel,
    userViewModel: UserViewModel
) {
    val context = LocalContext.current
    val usuario by userViewModel.usuario.collectAsState()
    val usuarioId = usuario?.id

    var filtro by remember { mutableStateOf(FiltroHistorico.TODOS) }
    var registrosLocais by remember { mutableStateOf<List<RegistroHistorico>>(emptyList()) }
    var ingressos by remember { mutableStateOf<List<MeuIngressoDto>>(emptyList()) }
    var carregandoIngressos by remember { mutableStateOf(false) }
    var erroIngressos by remember { mutableStateOf<String?>(null) }
    var pedidoResgate by remember { mutableStateOf<PedidoResgate?>(null) }

    LaunchedEffect(usuarioId) {
        registrosLocais = HistoricoManager.listar(context, usuarioId)
        if (usuarioId == null) return@LaunchedEffect
        carregandoIngressos = true
        apiCall { RetrofitClient.api.meusIngressos() }
            .onSuccess { ingressos = it; erroIngressos = null }
            .onFailure { erroIngressos = it.message }
        carregandoIngressos = false
    }

    FluxoResgate(
        pedido = pedidoResgate,
        userViewModel = userViewModel,
        onFinalizado = {
            pedidoResgate = null
            registrosLocais = HistoricoManager.listar(context, usuarioId)
        }
    )

    val entradas = remember(registrosLocais, ingressos, filtro) {
        val locais = registrosLocais
            .filter {
                when (filtro) {
                    FiltroHistorico.TODOS -> true
                    FiltroHistorico.COMPRAS -> it.tipo == TipoHistorico.COMPRA
                    FiltroHistorico.RESGATES -> it.tipo == TipoHistorico.RESGATE
                    FiltroHistorico.INGRESSOS -> false
                }
            }
            .map { EntradaHistorico.Local(it) }
        val tickets = if (filtro == FiltroHistorico.TODOS || filtro == FiltroHistorico.INGRESSOS)
            ingressos.map { EntradaHistorico.Ingresso(it, parseDataApi(it.jogo.dataHora)) }
        else emptyList()
        (locais + tickets).sortedByDescending { it.dataMillis }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = "HISTÓRICO",
            fontFamily = BebasNeue,
            fontSize = 24.sp,
            color = HomeColors.TextoBranco,
            modifier = Modifier.padding(start = 16.dp, top = 12.dp)
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(FiltroHistorico.values().toList()) { opcao ->
                val selecionado = opcao == filtro
                Surface(
                    onClick = { filtro = opcao },
                    shape = RoundedCornerShape(20.dp),
                    color = if (selecionado) HomeColors.Cards1 else HomeColors.CardEscuro,
                    border = if (!selecionado) BorderStroke(1.dp, HomeColors.CardEscuro) else null
                ) {
                    Text(
                        text = opcao.label,
                        fontFamily = BebasNeue,
                        fontSize = 14.sp,
                        color = if (selecionado) Color.White else HomeColors.TextoCinza,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
        }

        when {
            usuarioId == null -> MensagemVazia("Entre na sua conta\npara ver o histórico.")
            entradas.isEmpty() && carregandoIngressos -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                CircularProgressIndicator(color = HomeColors.Cards1)
            }
            entradas.isEmpty() -> MensagemVazia(
                erroIngressos?.takeIf { filtro == FiltroHistorico.INGRESSOS } ?: "Nada por aqui ainda."
            )
            else -> LazyColumn(
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(entradas, key = {
                    when (it) {
                        is EntradaHistorico.Local -> "l_${it.registro.id}"
                        is EntradaHistorico.Ingresso -> "i_${it.ingresso.id}"
                    }
                }) { entrada ->
                    when (entrada) {
                        is EntradaHistorico.Local -> when (entrada.registro.tipo) {
                            TipoHistorico.COMPRA -> CardCompra(
                                registro = entrada.registro,
                                onRepetir = {
                                    val itens = HistoricoManager.paraItensCarrinho(entrada.registro)
                                    if (itens.isEmpty()) {
                                        Toast.makeText(context, "Esses itens não estão mais no cardápio", Toast.LENGTH_LONG).show()
                                        return@CardCompra
                                    }
                                    val naoAdicionados = itens.count { !carrinhoViewModel.adicionarItem(it) }
                                    val faltando = entrada.registro.itens.size - itens.size + naoAdicionados
                                    if (faltando > 0) {
                                        Toast.makeText(context, "$faltando item(ns) não puderam ser adicionados", Toast.LENGTH_LONG).show()
                                    }
                                    navController.navigate("carrinho")
                                }
                            )
                            TipoHistorico.RESGATE -> CardResgateHistorico(
                                registro = entrada.registro,
                                onRepetir = { pedido -> pedidoResgate = pedido }
                            )
                        }
                        is EntradaHistorico.Ingresso -> CardIngresso(entrada.ingresso)
                    }
                }
            }
        }
    }
}

@Composable
private fun MensagemVazia(texto: String) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
            text = texto,
            fontFamily = BebasNeue,
            fontSize = 15.sp,
            color = HomeColors.TextoCinza,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun CardBase(
    icone: ImageVector,
    titulo: String,
    data: String,
    conteudo: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = HomeColors.CardEscuro),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icone, contentDescription = null, tint = HomeColors.Cards1, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = titulo,
                    fontFamily = BebasNeue,
                    fontSize = 16.sp,
                    color = HomeColors.TextoBranco,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Text(text = data, fontFamily = BebasNeue, fontSize = 12.sp, color = HomeColors.TextoCinza)
            }
            Spacer(Modifier.height(8.dp))
            conteudo()
        }
    }
}

@Composable
private fun BotaoRepetir(texto: String, habilitado: Boolean = true, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = habilitado,
        modifier = Modifier.fillMaxWidth().height(36.dp),
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = HomeColors.Cards1,
            disabledContainerColor = HomeColors.CardEscuro.copy(alpha = 0.5f)
        ),
        contentPadding = PaddingValues(0.dp)
    ) {
        Icon(Icons.Default.Replay, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(text = texto, fontFamily = BebasNeue, fontSize = 14.sp, color = Color.White)
    }
}

@Composable
private fun CardCompra(registro: RegistroHistorico, onRepetir: () -> Unit) {
    CardBase(
        icone = Icons.Default.RestaurantMenu,
        titulo = "COMPRA NA LANCHONETE",
        data = formatoTela.format(Date(registro.dataMillis))
    ) {
        registro.itens.groupBy { it.produtoId }.values.forEach { grupo ->
            val item = grupo.first()
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = "${grupo.size}x ${item.nome}",
                    fontFamily = BebasNeue,
                    fontSize = 14.sp,
                    color = HomeColors.TextoBranco
                )
                Text(
                    text = dinheiro(grupo.sumOf { it.precoTotal }),
                    fontFamily = BebasNeue,
                    fontSize = 14.sp,
                    color = HomeColors.TextoCinza
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(text = "TOTAL ${dinheiro(registro.total)}", fontFamily = BebasNeue, fontSize = 15.sp, color = HomeColors.TextoBranco, fontWeight = FontWeight.Bold)
            if (registro.pontos > 0) {
                Text(text = "+${registro.pontos} pts", fontFamily = BebasNeue, fontSize = 14.sp, color = HomeColors.Cards1)
            }
        }
        Spacer(Modifier.height(10.dp))
        BotaoRepetir("REPETIR PEDIDO", onClick = onRepetir)
    }
}

@Composable
private fun CardResgateHistorico(registro: RegistroHistorico, onRepetir: (PedidoResgate) -> Unit) {
    val item = registro.itens.firstOrNull() ?: return
    // Usa o custo atual do produto; se ele saiu do cardápio de pontos, não dá para repetir.
    val produtoAtual = produtosAlimentacaoMock.find { it.id == item.produtoId }
    val pontosAtuais = produtoAtual?.pontos?.takeIf { it > 0 }

    CardBase(
        icone = Icons.Default.LocalFireDepartment,
        titulo = "RESGATE COM PONTOS",
        data = formatoTela.format(Date(registro.dataMillis))
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(text = item.nome, fontFamily = BebasNeue, fontSize = 14.sp, color = HomeColors.TextoBranco)
            Text(text = "- ${registro.pontos} pts", fontFamily = BebasNeue, fontSize = 14.sp, color = HomeColors.Cards1)
        }
        registro.codigo?.let {
            Text(text = "CÓDIGO $it", fontFamily = BebasNeue, fontSize = 12.sp, color = HomeColors.TextoCinza, letterSpacing = 1.sp)
        }
        Spacer(Modifier.height(10.dp))
        BotaoRepetir(
            texto = if (pontosAtuais != null) "RESGATAR NOVAMENTE" else "INDISPONÍVEL",
            habilitado = pontosAtuais != null,
            onClick = {
                if (pontosAtuais != null) {
                    onRepetir(PedidoResgate(item.produtoId, item.nome, pontosAtuais))
                }
            }
        )
    }
}

/** Ingressos aparecem no histórico, mas não podem ser repetidos. */
@Composable
private fun CardIngresso(ingresso: MeuIngressoDto) {
    val jogo = ingresso.jogo
    val dataJogo = parseDataApi(jogo.dataHora)
    CardBase(
        icone = Icons.Default.ConfirmationNumber,
        titulo = "INGRESSO",
        data = if (dataJogo > 0) formatoTela.format(Date(dataJogo)) else jogo.dataHora
    ) {
        Text(
            text = "${jogo.mandante.nome} x ${jogo.visitante.nome}",
            fontFamily = BebasNeue,
            fontSize = 15.sp,
            color = HomeColors.TextoBranco
        )
        val local = listOfNotNull(
            ingresso.setor,
            ingresso.fila?.let { "Fila $it" },
            ingresso.cadeira?.let { "Cadeira $it" }
        ).joinToString(" • ")
        Text(text = local, fontFamily = BebasNeue, fontSize = 13.sp, color = HomeColors.TextoCinza)
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(text = dinheiro(ingresso.preco), fontFamily = BebasNeue, fontSize = 14.sp, color = HomeColors.TextoBranco)
            Text(text = ingresso.status.uppercase(), fontFamily = BebasNeue, fontSize = 13.sp, color = HomeColors.Cards1)
        }
    }
}

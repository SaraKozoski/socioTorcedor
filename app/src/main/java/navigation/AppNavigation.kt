package com.wideias.sociotorcedor.navigation

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.NavType
import androidx.navigation.navArgument
import com.wideias.sociotorcedor.ui.home.HeaderSection
import com.wideias.sociotorcedor.ui.home.HomeScreen
import com.wideias.sociotorcedor.ui.planos.PlanoDetalheScreen
import com.wideias.sociotorcedor.ui.planos.PlanosScreen
import com.wideias.sociotorcedor.ui.time.TimeScreen
import com.wideias.sociotorcedor.ui.time.JogadorDetalheScreen
import com.wideias.sociotorcedor.ui.alimentacao.ProdutosAlimentacaoScreen
import com.wideias.sociotorcedor.ui.alimentacao.DescricaoProdutoAlimentacaoScreen
import com.wideias.sociotorcedor.ui.alimentacao.CarrinhoScreen
import com.wideias.sociotorcedor.ui.alimentacao.CarrinhoViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.wideias.sociotorcedor.viewmodel.UserViewModel
import com.wideias.sociotorcedor.ui.login.LoginScreen
import com.wideias.sociotorcedor.ui.credito.CreditoScreen  
import com.wideias.sociotorcedor.ui.pagamentos.PagamentoScreen
import com.wideias.sociotorcedor.ui.perfil.ProfileScreen
import com.wideias.sociotorcedor.ui.cadastro.CadastroScreen
import com.wideias.sociotorcedor.ui.meueespaco.MeuEspacoScreen
import com.wideias.sociotorcedor.ui.apostas.ApostasScreen
import com.wideias.sociotorcedor.ui.ingressos.ComprarIngressosScreen
import com.wideias.sociotorcedor.ui.historico.HistoricoScreen



sealed class Tela(val rota: String) {
    object Home         : Tela("home")
    object Lanchonete   : Tela("lanchonete")
    object Planos       : Tela("planos")
    object PlanoDetalhe : Tela("plano_detalhe/{tipoPlano}") {
        fun comTipo(tipo: String) = "plano_detalhe/$tipo"
    }
    object Time : Tela("time")
    object Perfil : Tela("perfil")
    object Ingresso : Tela("ingresso")

}

private val telasComNavegacao = listOf(
    Tela.Home.rota,
    Tela.Lanchonete.rota,
    Tela.Ingresso.rota,
    Tela.Planos.rota,
    Tela.Time.rota,
    Tela.Perfil.rota,
    "credito",
    "meueespaco",
    "plano_detalhe",
    "carrinho",
    "login",
    "pagamento_alimentacao",
    "cadastro",
    "apostas",
    "historico"
)

@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val rotaAtual = backStackEntry?.destination?.route
    val carrinhoViewModel: CarrinhoViewModel = viewModel()
    val userViewModel: UserViewModel = viewModel()

    val mostrarNavegacao = telasComNavegacao.any { rota ->
        rotaAtual?.startsWith(rota) == true
    }

    if (mostrarNavegacao) {
        Scaffold(
            topBar = { HeaderSection(navController = navController,  userViewModel = userViewModel) },
            bottomBar = { BottomNavigationBar(navController = navController) }
        ) { innerPadding ->
            NavegacaoInterna(
                navController = navController,
                modifier = Modifier.padding(innerPadding),
                carrinhoViewModel = carrinhoViewModel,
                userViewModel = userViewModel
            )
        }
    } else {
        NavegacaoInterna(
            navController = navController,
            modifier = Modifier,
            carrinhoViewModel = carrinhoViewModel,
            userViewModel = userViewModel
        )
    }
}

@Composable
fun NavegacaoInterna(
    navController: NavController,
    modifier: Modifier,
    carrinhoViewModel: CarrinhoViewModel,
    userViewModel: UserViewModel
) {
    NavHost(
        navController = navController as androidx.navigation.NavHostController,
        startDestination = Tela.Home.rota,
        modifier = modifier,
        enterTransition = { fadeIn(animationSpec = tween(220)) },
        exitTransition = { fadeOut(animationSpec = tween(220)) },
        popEnterTransition = { fadeIn(animationSpec = tween(220)) },
        popExitTransition = { fadeOut(animationSpec = tween(220)) }
    ) {
        composable(Tela.Home.rota) {
            HomeScreen(navController = navController, userViewModel = userViewModel)
        }

        composable("login") {
            LoginScreen(
                onLoginSucesso = { navController.navigate(Tela.Home.rota) },
                onCadastroClick = {  navController.navigate("cadastro")  },
                userViewModel = userViewModel
            )
        }

        composable("cadastro") {
            CadastroScreen(
                onCadastroSucesso = { navController.navigate("home") },
                onLoginClick      = { navController.popBackStack() },
                userViewModel     = userViewModel
            )
        }

        composable("credito") {
            CreditoScreen(navController = navController, userViewModel = userViewModel)
        }

        composable(Tela.Ingresso.rota) {
            ComprarIngressosScreen(navController = navController, userViewModel = userViewModel, jogoIdSelecionado = -1)
        }

        composable(
            route = Tela.Ingresso.rota + "/{jogoId}",
            arguments = listOf(navArgument("jogoId") {
            type = NavType.IntType
            defaultValue = -1
            })
        ) { backStackEntry ->
               val jogoId = backStackEntry.arguments?.getInt("jogoId") ?: -1
               ComprarIngressosScreen(
                    navController = navController,
                    userViewModel = userViewModel,
                    jogoIdSelecionado = jogoId
                )
        }


        composable(Tela.Planos.rota) {
            val temPlano = userViewModel.temPlano
            if (temPlano) {
                MeuEspacoScreen(
                    navController = navController,
                    userViewModel = userViewModel
                )
            } else {
                PlanosScreen(navController = navController)
            }
        }
 
        composable("meueespaco") {
            MeuEspacoScreen(
                navController = navController,
                userViewModel = userViewModel
            )
        }
        
        

        composable(Tela.Lanchonete.rota) {
            ProdutosAlimentacaoScreen(navController, carrinhoViewModel, userViewModel)
        }

        composable(Tela.Perfil.rota) {
            ProfileScreen(
                navController = navController,
                userViewModel = userViewModel,
                onVoltarClick = { navController.popBackStack() },
                onEsqueciSenhaClick = { /* TODO: navegar para tela de recuperação de senha */ }
            )
        }

        composable("descricao_produto_alimentacao/{produtoId}") { backStackEntry ->
            val id = backStackEntry.arguments?.getString("produtoId") ?: "1"
            DescricaoProdutoAlimentacaoScreen(
                produtoId = id,
                navController = navController,
                carrinhoViewModel = carrinhoViewModel
            )
        }

        composable("historico") {
            HistoricoScreen(
                navController = navController,
                carrinhoViewModel = carrinhoViewModel,
                userViewModel = userViewModel
            )
        }

        composable("apostas") {
            ApostasScreen( navController = navController)
        }

        composable("carrinho") {
            CarrinhoScreen(
                navController = navController,
                carrinhoViewModel = carrinhoViewModel,
                userViewModel = userViewModel
            )
        }

        composable("pagamento_alimentacao") {
            PagamentoScreen(
                navController = navController,
                carrinhoViewModel = carrinhoViewModel,
                userViewModel = userViewModel
            )
        }

        composable(
            route = Tela.PlanoDetalhe.rota,
            enterTransition = {
                slideInVertically(
                    initialOffsetY = { it },
                    animationSpec = tween(320, easing = FastOutSlowInEasing)
                )
            },
            exitTransition = { fadeOut(animationSpec = tween(1)) },
            popEnterTransition = { fadeIn(animationSpec = tween(1)) },
            popExitTransition = {
                slideOutVertically(
                    targetOffsetY = { it },
                    animationSpec = tween(300, easing = FastOutSlowInEasing)
                )
            }
        ) { backStackEntry ->
            val tipoPlano = backStackEntry.arguments?.getString("tipoPlano") ?: "RED"
            PlanoDetalheScreen(tipoPlano = tipoPlano, navController = navController, userViewModel = userViewModel)
        }

        composable(Tela.Time.rota) {
            TimeScreen(navController = navController)
        }

        composable("jogador/{atletaId}") { backStackEntry ->
            val id = backStackEntry.arguments?.getString("atletaId")?.toInt() ?: 0
            JogadorDetalheScreen(atletaId = id, navController = navController)
        }
    }
}
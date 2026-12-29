package com.hos.games.fundmanager

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.hos.games.fundmanager.data.local.AppDatabase
import com.hos.games.fundmanager.data.local.SessionManager
import com.hos.games.fundmanager.data.remote.FirebaseUserSync
import com.hos.games.fundmanager.data.repository.AuthRepository
import com.hos.games.fundmanager.data.repository.JobOfferRepository
import com.hos.games.fundmanager.data.repository.MarketDataRepository
import com.hos.games.fundmanager.data.repository.ObjectiveRepository
import com.hos.games.fundmanager.ui.auth.AuthViewModel
import com.hos.games.fundmanager.ui.auth.CreateProfileScreen
import com.hos.games.fundmanager.ui.auth.ForgotPasswordScreen
import com.hos.games.fundmanager.ui.auth.LoginScreen
import com.hos.games.fundmanager.ui.board.FirstBoardMeetingScreen
import com.hos.games.fundmanager.ui.main.GameViewModel
import com.hos.games.fundmanager.ui.main.MainDashboardScreen
import com.hos.games.fundmanager.ui.offers.JobOfferDetailScreen
import com.hos.games.fundmanager.ui.offers.JobOffersScreen
import com.hos.games.fundmanager.ui.offers.JobOffersViewModel
import com.hos.games.fundmanager.ui.theme.BrandGreen
import com.hos.games.fundmanager.ui.theme.FundManagerTheme
import com.hos.games.fundmanager.ui.theme.PureBlack
import com.hos.games.fundmanager.ui.theme.TextPrimary

object Routes {
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val FORGOT_PASSWORD = "forgot_password"
    const val JOB_OFFERS = "job_offers"
    const val JOB_OFFER_DETAIL = "job_offer_detail"
    const val FIRST_BOARD_MEETING = "first_board_meeting"
    const val MAIN_DASHBOARD = "main_dashboard"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val context = applicationContext
            val db = remember { AppDatabase.getInstance(context) }
            val sessionManager = remember { SessionManager(context) }
            val authRepository = remember {
                AuthRepository(
                    userDao = db.userProfileDao(),
                    firebaseSync = FirebaseUserSync(context)
                )
            }
            val jobOfferRepository = remember {
                JobOfferRepository(
                    context = context,
                    jobOfferDao = db.jobOfferDao()
                )
            }
            val objectiveRepository = remember {
                ObjectiveRepository(
                    context = context,
                    objectiveDao = db.objectiveDao()
                )
            }
            val marketRepository = remember {
                MarketDataRepository(context)
            }
            val authViewModel: AuthViewModel = viewModel(
                factory = AuthViewModel.Factory(authRepository, sessionManager)
            )
            val offersViewModel: JobOffersViewModel = viewModel(
                factory = JobOffersViewModel.Factory(jobOfferRepository, objectiveRepository)
            )
            val firebaseUserSync = remember { FirebaseUserSync(context) }
            val reviewPromptManager = remember { com.hos.games.fundmanager.data.local.ReviewPromptManager(context) }
            val gameViewModel: GameViewModel = viewModel(
                factory = GameViewModel.Factory(
                    marketRepository = marketRepository,
                    objectiveRepository = objectiveRepository,
                    gameSaveDao = db.gameSaveDao(),
                    jobOfferDao = db.jobOfferDao(),
                    firebaseUserSync = firebaseUserSync,
                    userProfileDao = db.userProfileDao(),
                    reviewPromptManager = reviewPromptManager,
                    resumeDao = db.resumeDao()
                )
            )
            LaunchedEffect(authViewModel.currentUser?.userId) {
                gameViewModel.setCurrentUser(
                    userId = authViewModel.currentUser?.userId,
                    playerName = authViewModel.currentUser?.playerName ?: "Player"
                )
            }
            LaunchedEffect(gameViewModel.playerStars) {
                offersViewModel.updatePlayerStars(gameViewModel.playerStars)
            }
            val navController = rememberNavController()

            FundManagerTheme {
                Surface(
                    color = PureBlack,
                    modifier = Modifier
                        .fillMaxSize()
                        .safeDrawingPadding()
                ) {
                    if (!authViewModel.isSessionChecked) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .background(PureBlack)
                        ) {
                            CircularProgressIndicator(color = BrandGreen)
                        }
                    } else {
                        var isLoadingGame by remember { mutableStateOf(false) }
                        val startRoute = if (authViewModel.currentUser != null) {
                            Routes.JOB_OFFERS
                        } else {
                            Routes.LOGIN
                        }

                        Box(modifier = Modifier.fillMaxSize()) {
                        NavHost(
                            navController = navController,
                            startDestination = startRoute
                        ) {
                            composable(Routes.LOGIN) {
                                LoginScreen(
                                    viewModel = authViewModel,
                                    onNavigateToRegister = {
                                        navController.navigate(Routes.REGISTER)
                                    },
                                    onNavigateToForgotPassword = {
                                        navController.navigate(Routes.FORGOT_PASSWORD)
                                    },
                                    onLoginSuccess = {
                                        navController.navigate(Routes.JOB_OFFERS) {
                                            popUpTo(Routes.LOGIN) { inclusive = true }
                                        }
                                    }
                                )
                            }
                            composable(Routes.REGISTER) {
                                CreateProfileScreen(
                                    viewModel = authViewModel,
                                    onNavigateToLogin = {
                                        navController.popBackStack()
                                    },
                                    onRegisterSuccess = {
                                        navController.navigate(Routes.JOB_OFFERS) {
                                            popUpTo(Routes.LOGIN) { inclusive = true }
                                        }
                                    }
                                )
                            }
                            composable(Routes.FORGOT_PASSWORD) {
                                ForgotPasswordScreen(
                                    viewModel = authViewModel,
                                    onNavigateToLogin = {
                                        navController.popBackStack()
                                    }
                                )
                            }
                            composable(Routes.JOB_OFFERS) {
                                LaunchedEffect(Unit) {
                                    gameViewModel.refreshGlobalLeaderboard()
                                }
                                JobOffersScreen(
                                    viewModel = offersViewModel,
                                    playerName = authViewModel.currentUser?.playerName ?: "Player",
                                    currentUserId = authViewModel.currentUser?.userId,
                                    careerEarningsUsd = gameViewModel.careerBaseEarningsUsd +
                                        (gameViewModel.savedGamePreview?.let { it.salaryEarnedUsd + it.bonusEarnedUsd } ?: 0.0),
                                    leaderboard = gameViewModel.globalLeaderboard,
                                    savedGame = gameViewModel.savedGamePreview,
                                    currentDateLabel = gameViewModel.careerFullMonthYearLabel(),
                                    careerWeekIndex = gameViewModel.careerWeekIndex,
                                    careerHistory = gameViewModel.careerHistory,
                                    careerSkills = gameViewModel.getCareerSkills(),
                                    boardMeetingsSurvived = gameViewModel.totalBoardMeetingsSurvived(),
                                    onContinueSavedGame = {
                                        isLoadingGame = true
                                        gameViewModel.resumeSavedGame {
                                            isLoadingGame = false
                                            navController.navigate(Routes.MAIN_DASHBOARD)
                                        }
                                    },
                                    onResignSavedGame = {
                                        gameViewModel.resignActiveGame()
                                    },
                                    onOfferClick = { offer ->
                                        offersViewModel.selectOffer(offer)
                                        navController.navigate(Routes.JOB_OFFER_DETAIL)
                                    },
                                    onLogout = {
                                        offersViewModel.clearAcceptedOffer()
                                        authViewModel.logout()
                                        navController.navigate(Routes.LOGIN) {
                                            popUpTo(0) { inclusive = true }
                                        }
                                    }
                                )
                            }
                            composable(Routes.JOB_OFFER_DETAIL) {
                                val offer = offersViewModel.selectedOffer
                                if (offer != null) {
                                    JobOfferDetailScreen(
                                        offer = offer,
                                        playerStars = offersViewModel.playerStars,
                                        onBack = { navController.popBackStack() },
                                        onAcceptOffer = { accepted ->
                                            isLoadingGame = true
                                            offersViewModel.acceptOffer(accepted) {
                                                isLoadingGame = false
                                                navController.navigate(Routes.FIRST_BOARD_MEETING) {
                                                    popUpTo(Routes.JOB_OFFERS) { inclusive = false }
                                                }
                                            }
                                        }
                                    )
                                }
                            }
                            composable(Routes.FIRST_BOARD_MEETING) {
                                val offer = offersViewModel.acceptedOffer
                                if (offer != null) {
                                    FirstBoardMeetingScreen(
                                        offer = offer,
                                        objectives = offersViewModel.assignedObjectives,
                                        startMonthYearLabel = gameViewModel.careerMonthYearLabel(),
                                        onDeployCapital = {
                                            gameViewModel.startCareer(
                                                offer = offer,
                                                initialObjectives = offersViewModel.assignedObjectives
                                            )
                                            navController.navigate(Routes.MAIN_DASHBOARD) {
                                                popUpTo(Routes.FIRST_BOARD_MEETING) { inclusive = true }
                                            }
                                        }
                                    )
                                }
                            }
                            composable(Routes.MAIN_DASHBOARD) {
                                MainDashboardScreen(
                                    gameViewModel = gameViewModel,
                                    playerName = authViewModel.currentUser?.playerName ?: "Player",
                                    onBackToOffers = {
                                        offersViewModel.clearAcceptedOffer()
                                        navController.popBackStack(Routes.JOB_OFFERS, inclusive = false)
                                    },
                                    onLogout = {
                                        offersViewModel.clearAcceptedOffer()
                                        authViewModel.logout()
                                        navController.navigate(Routes.LOGIN) {
                                            popUpTo(0) { inclusive = true }
                                        }
                                    }
                                )
                            }
                        }
                        if (isLoadingGame) {
                            BullGameLoadingOverlay()
                        }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BullGameLoadingOverlay() {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(PureBlack.copy(alpha = 0.88f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    color = BrandGreen,
                    strokeWidth = 3.5.dp,
                    modifier = Modifier.size(92.dp)
                )
                Image(
                    painter = painterResource(id = R.drawable.bull_logo),
                    contentDescription = "Billionaire Fund logo",
                    modifier = Modifier.size(54.dp)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Loading game...",
                color = TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

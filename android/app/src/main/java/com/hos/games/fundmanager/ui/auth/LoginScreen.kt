package com.hos.games.fundmanager.ui.auth

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hos.games.fundmanager.R
import com.hos.games.fundmanager.ui.components.AuthErrorBanner
import com.hos.games.fundmanager.ui.components.GreenTextLink
import com.hos.games.fundmanager.ui.components.LabeledInputField
import com.hos.games.fundmanager.ui.components.PrimaryGreenButton
import com.hos.games.fundmanager.ui.theme.BrandGreen
import com.hos.games.fundmanager.ui.theme.PureBlack
import com.hos.games.fundmanager.ui.theme.TextSecondary
import com.hos.games.fundmanager.ui.theme.TextPrimary

@Composable
fun LoginScreen(
    viewModel: AuthViewModel,
    onNavigateToRegister: () -> Unit,
    onNavigateToForgotPassword: () -> Unit,
    onLoginSuccess: () -> Unit
) {
    var playerName by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PureBlack)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 24.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            Image(
                painter = painterResource(id = R.drawable.bull_logo),
                contentDescription = "Billionaire Fund logo",
                modifier = Modifier.size(112.dp)
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Billionaire Fund:\nTycoon Sim",
                color = TextPrimary,
                fontSize = 32.sp,
                lineHeight = 38.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Invest. Survive the board.",
                color = BrandGreen,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
        }

        Spacer(modifier = Modifier.height(34.dp))

        LabeledInputField(
            label = "Player name",
            value = playerName,
            onValueChange = {
                playerName = it
                viewModel.clearMessages()
            },
            placeholder = "Your player name"
        )
        Spacer(modifier = Modifier.height(22.dp))
        LabeledInputField(
            label = "Password",
            value = password,
            onValueChange = {
                password = it
                viewModel.clearMessages()
            },
            placeholder = "Your password",
            isPassword = true
        )

        if (viewModel.infoMessage != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = viewModel.infoMessage ?: "",
                color = BrandGreen,
                fontSize = 13.sp,
                modifier = Modifier.fillMaxWidth()
            )
        }
        AuthErrorBanner(viewModel.errorMessage)

        Spacer(modifier = Modifier.weight(1f, fill = true))
        Spacer(modifier = Modifier.height(32.dp))

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            GreenTextLink(
                text = "Forgot password?",
                onClick = {
                    viewModel.clearMessages()
                    onNavigateToForgotPassword()
                }
            )
            Spacer(modifier = Modifier.height(18.dp))
            PrimaryGreenButton(
                text = "Log in",
                isLoading = viewModel.isLoading,
                onClick = { viewModel.login(playerName, password, onLoginSuccess) }
            )
            Spacer(modifier = Modifier.height(18.dp))
            GreenTextLink(
                text = "New here? Create profile",
                onClick = {
                    viewModel.clearMessages()
                    onNavigateToRegister()
                }
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun StockGrowthHeaderChart(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val baselineY = h * 0.80f

        drawLine(
            color = TextSecondary.copy(alpha = 0.45f),
            start = Offset(0f, baselineY),
            end = Offset(w, baselineY),
            strokeWidth = 1.5.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 10f), 0f)
        )

        val points = listOf(
            0.00f to 0.90f,
            0.06f to 0.78f,
            0.12f to 0.91f,
            0.18f to 0.71f,
            0.23f to 0.75f,
            0.30f to 0.56f,
            0.38f to 0.67f,
            0.44f to 0.57f,
            0.50f to 0.75f,
            0.57f to 0.45f,
            0.62f to 0.55f,
            0.70f to 0.31f,
            0.77f to 0.46f,
            0.84f to 0.31f,
            0.89f to 0.41f,
            0.96f to 0.14f
        )

        val path = Path().apply {
            points.forEachIndexed { idx, (px, py) ->
                val x = w * px
                val y = h * py
                if (idx == 0) moveTo(x, y) else lineTo(x, y)
            }
        }

        drawPath(
            path = path,
            color = BrandGreen,
            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        val (lastX, lastY) = points.last()
        drawCircle(
            color = BrandGreen,
            radius = 4.5.dp.toPx(),
            center = Offset(w * lastX, h * lastY)
        )
    }
}

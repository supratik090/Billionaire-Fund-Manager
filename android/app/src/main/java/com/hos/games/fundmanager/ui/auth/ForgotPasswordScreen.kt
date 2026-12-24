package com.hos.games.fundmanager.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hos.games.fundmanager.ui.components.AuthErrorBanner
import com.hos.games.fundmanager.ui.components.GreenTextLink
import com.hos.games.fundmanager.ui.components.LabeledInputField
import com.hos.games.fundmanager.ui.components.PrimaryGreenButton
import com.hos.games.fundmanager.ui.theme.PureBlack
import com.hos.games.fundmanager.ui.theme.TextPrimary
import com.hos.games.fundmanager.ui.theme.TextSecondary

@Composable
fun ForgotPasswordScreen(
    viewModel: AuthViewModel,
    onNavigateToLogin: () -> Unit
) {
    var playerName by remember { mutableStateOf("") }
    var passphrase by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PureBlack)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 32.dp)
    ) {
        Text(
            text = "Forgot password",
            color = TextPrimary,
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Use the passphrase you set at registration.",
            color = TextSecondary,
            fontSize = 15.sp
        )

        Spacer(modifier = Modifier.height(28.dp))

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
            label = "Recovery passphrase",
            value = passphrase,
            onValueChange = {
                passphrase = it
                viewModel.clearMessages()
            },
            placeholder = "The words you set at registration"
        )
        Spacer(modifier = Modifier.height(22.dp))
        LabeledInputField(
            label = "New password",
            value = newPassword,
            onValueChange = {
                newPassword = it
                viewModel.clearMessages()
            },
            placeholder = "At least 8 characters",
            isPassword = true
        )

        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Without the passphrase, the password cannot be recovered. You would need to create a new profile.",
            color = TextSecondary,
            fontSize = 13.sp,
            lineHeight = 19.sp
        )

        AuthErrorBanner(viewModel.errorMessage)

        Spacer(modifier = Modifier.weight(1f, fill = true))
        Spacer(modifier = Modifier.height(28.dp))

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            PrimaryGreenButton(
                text = "Reset password",
                isLoading = viewModel.isLoading,
                onClick = {
                    viewModel.resetPassword(
                        playerName = playerName,
                        passphrase = passphrase,
                        newPassword = newPassword,
                        onSuccess = onNavigateToLogin
                    )
                }
            )
            Spacer(modifier = Modifier.height(18.dp))
            GreenTextLink(
                text = "Back to log in",
                onClick = {
                    viewModel.clearMessages()
                    onNavigateToLogin()
                }
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}

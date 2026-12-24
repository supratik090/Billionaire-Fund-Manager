package com.hos.games.fundmanager.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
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
import com.hos.games.fundmanager.ui.theme.AmberWarning
import com.hos.games.fundmanager.ui.theme.BrandGreen
import com.hos.games.fundmanager.ui.theme.GreenOnPrimary
import com.hos.games.fundmanager.ui.theme.PureBlack
import com.hos.games.fundmanager.ui.theme.TextPrimary
import com.hos.games.fundmanager.ui.theme.TextSecondary

@Composable
fun CreateProfileScreen(
    viewModel: AuthViewModel,
    onNavigateToLogin: () -> Unit,
    onRegisterSuccess: () -> Unit
) {
    var playerName by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passphrase by remember { mutableStateOf("") }
    var confirmedSaved by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PureBlack)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 32.dp)
    ) {
        Text(
            text = "Create profile",
            color = TextPrimary,
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Your career is saved on this phone. No internet needed.",
            color = TextSecondary,
            fontSize = 15.sp,
            lineHeight = 22.sp
        )

        Spacer(modifier = Modifier.height(28.dp))

        LabeledInputField(
            label = "Player name",
            value = playerName,
            onValueChange = {
                playerName = it
                viewModel.clearMessages()
            },
            placeholder = "Name shown to the board"
        )
        Spacer(modifier = Modifier.height(22.dp))
        LabeledInputField(
            label = "Password",
            value = password,
            onValueChange = {
                password = it
                viewModel.clearMessages()
            },
            placeholder = "At least 8 characters",
            isPassword = true
        )
        Spacer(modifier = Modifier.height(22.dp))
        LabeledInputField(
            label = "Recovery passphrase",
            value = passphrase,
            onValueChange = {
                passphrase = it
                viewModel.clearMessages()
            },
            placeholder = "Four or more words you will remember"
        )

        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "Write it down. It is the only way to reset your password offline.",
            color = AmberWarning,
            fontSize = 13.sp,
            lineHeight = 19.sp
        )

        Spacer(modifier = Modifier.height(20.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { confirmedSaved = !confirmedSaved }
        ) {
            Checkbox(
                checked = confirmedSaved,
                onCheckedChange = { confirmedSaved = it },
                colors = CheckboxDefaults.colors(
                    checkedColor = BrandGreen,
                    uncheckedColor = TextPrimary,
                    checkmarkColor = GreenOnPrimary
                )
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "I have saved my passphrase",
                color = TextPrimary,
                fontSize = 15.sp
            )
        }

        AuthErrorBanner(viewModel.errorMessage)

        Spacer(modifier = Modifier.weight(1f, fill = true))
        Spacer(modifier = Modifier.height(28.dp))

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            PrimaryGreenButton(
                text = "Create profile",
                isLoading = viewModel.isLoading,
                onClick = {
                    viewModel.register(
                        playerName = playerName,
                        password = password,
                        passphrase = passphrase,
                        confirmedSaved = confirmedSaved,
                        onSuccess = onRegisterSuccess
                    )
                }
            )
            Spacer(modifier = Modifier.height(18.dp))
            GreenTextLink(
                text = "Have a profile? Log in",
                onClick = {
                    viewModel.clearMessages()
                    onNavigateToLogin()
                }
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}

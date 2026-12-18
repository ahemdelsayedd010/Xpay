package com.example.xpay.ui.registration

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.xpay.R
import com.example.xpay.ui.cards.CardValidator
import com.example.xpay.ui.theme.FieldBorder
import com.example.xpay.ui.theme.FieldBorderFocused
import com.example.xpay.ui.theme.LabelColor
import com.example.xpay.ui.theme.LightBg
import com.example.xpay.ui.theme.PlaceholderColor
import com.example.xpay.ui.theme.PrimaryButton
import com.example.xpay.ui.theme.XpayTheme

@Composable
fun Login(
    onGetStartedClick: (String) -> Unit = {}
) {
    var userName by rememberSaveable { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LightBg)
    ) {
        Box(
            modifier = Modifier
                .shadow(
                    elevation = 15.dp,
                    spotColor = Color.Black,
                    ambientColor = Color.White
                )
        ) {
            Image(
                painter = painterResource(R.drawable.login_logo),
                contentDescription = "login logo",
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.55f),
                contentScale = ContentScale.FillBounds
            )
        }
        Spacer(modifier = Modifier.height(12.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Welcome to Xpay.",
                fontSize = 35.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black
            )
            Text(
                text = "Track your financial activities easily, in a way that fits your pocket.",
                fontSize = 14.sp,
                color = Color.Gray,
                modifier = Modifier,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(16.dp))
            SetUserName(
                label = "Enter Your Name",
                value = userName,
                onValueChange = { input ->
                    userName = input
                        .filter { it.isLetter() || it == ' ' }
                        .take(CardValidator.HOLDER_MAX_LENGTH)
                },
                placeholder = "Ahmed ElSayed",
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Next
                )
            )

            Button(
                onClick = { onGetStartedClick(userName) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(55.dp),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = PrimaryButton,
                    contentColor = Color.White
                )
            ) {
                Text(
                    text = "Go started",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Normal
                )
            }
        }
    }
}

@Composable
fun SetUserName(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    error: String? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None
) {
    var hadFocus by remember { mutableStateOf(false) }
    var showError by remember { mutableStateOf(false) }
    val visibleError = if (showError) error else null

    Column(modifier = modifier) {
        FieldLabel(label)
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { focus ->
                    if (hadFocus && !focus.isFocused) showError = true
                    hadFocus = focus.isFocused
                },
            placeholder = {
                Text(text = placeholder, color = PlaceholderColor, fontSize = 14.sp)
            },
            supportingText = {
                Text(text = visibleError.orEmpty(), fontSize = 11.sp)
            },
            isError = visibleError != null,
            singleLine = true,
            keyboardOptions = keyboardOptions,
            visualTransformation = visualTransformation,
            shape = RoundedCornerShape(20.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White,
                errorContainerColor = Color.White,
                focusedBorderColor = FieldBorderFocused,
                unfocusedBorderColor = FieldBorder,
                focusedTextColor = Color.Black,
                unfocusedTextColor = Color.Black
            )
        )
    }
}

@Composable
private fun FieldLabel(text: String) {
    Text(
        text = text,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        color = LabelColor
    )
}

@Preview(showBackground = true)
@Composable
fun LoginPreview() {
    XpayTheme {
        Login()
    }
}

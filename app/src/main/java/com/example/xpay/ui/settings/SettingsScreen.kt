package com.example.xpay.ui.settings

import android.Manifest
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.xpay.R
import com.example.xpay.XpayApp
import com.example.xpay.data.local.entities.UserAccountEntity
import com.example.xpay.ui.components.BlurredLoadingOverlay
import com.example.xpay.ui.theme.CardSurfaceLight
import com.example.xpay.ui.theme.DebitRed
import com.example.xpay.ui.theme.LightBg
import com.example.xpay.ui.theme.XpayTheme

private fun buildAccountFeatures(userName: String, smsStatus: String) = listOf(
    Feature("Account Profile", R.drawable.ic_account_profile, userName),
    Feature("SMS", R.drawable.ic_sms, smsStatus),
    Feature("Notifications", R.drawable.ic_bell_simple, "Enabled"),
    Feature("Security & PIN", R.drawable.ic_lock, "Protected")
)

private val preferenceFeatures = listOf(
    Feature("Currency", R.drawable.ic_currency_circle_dollar, "USD ($)"),
    Feature("Language", R.drawable.ic_language, "English"),
    Feature("Payment Methods", R.drawable.ic_cards, "2 Active Cards")
)

private val supportFeatures = listOf(
    Feature("Help & Support", R.drawable.ic_support),
    Feature("App Version", R.drawable.ic_info, "v1.0.0")
)

@Composable
fun SettingsScreen(
    onBackClick: () -> Unit = {},
    onSmsClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val app = remember(context) { context.applicationContext as? XpayApp }
    val userAccount by produceState<UserAccountEntity?>(initialValue = null, app) {
        app?.accountRepository?.account?.collect { value = it }
    }

    val userName = userAccount?.name?.ifBlank { "New User" } ?: "New User"
    val userEmail = remember(userName) {
        val handle = userName.lowercase().trim().replace("\\s+".toRegex(), ".")
        "$handle@xpay.com"
    }
    val initials = remember(userName) {
        val parts = userName.split(" ").filter { it.isNotBlank() }
        if (parts.size >= 2) {
            "${parts[0].first().uppercaseChar()}${parts[1].first().uppercaseChar()}"
        } else if (parts.isNotEmpty() && parts[0].length >= 2) {
            parts[0].take(2).uppercase()
        } else {
            "XP"
        }
    }

    fun currentSmsStatus(): String {
        if (isPreview) return "Not Connected"
        val hasReceive = context.hasPermission(Manifest.permission.RECEIVE_SMS)
        val hasRead = context.hasPermission(Manifest.permission.READ_SMS)
        return when {
            hasReceive && hasRead -> "Connected"
            hasReceive || hasRead -> "Partial"
            else -> "Not Connected"
        }
    }

    var smsStatus by remember { mutableStateOf(currentSmsStatus()) }

    if (!isPreview) {
        DisposableEffect(lifecycleOwner) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    smsStatus = currentSmsStatus()
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
            }
        }
    }

    val accountFeatures = remember(userName, smsStatus) { buildAccountFeatures(userName, smsStatus) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(LightBg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // Header Bar
            SettingsTopBar(onBackClick = onBackClick)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Spacer(modifier = Modifier.height(8.dp))

                // Profile Header Card
                UserProfileSection(
                    userName = userName,
                    userEmail = userEmail,
                    initials = initials
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Account Section
                SettingsSectionGroup(
                    sectionTitle = "Account & Security",
                    features = accountFeatures,
                    onFeatureClick = { feature ->
                        if (feature.title == "SMS") {
                            onSmsClick()
                        }
                    }
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Preferences Section
                SettingsSectionGroup(
                    sectionTitle = "Preferences",
                    features = preferenceFeatures
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Support Section
                SettingsSectionGroup(
                    sectionTitle = "Support & About",
                    features = supportFeatures
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Log Out Button
                LogoutButton()

                Spacer(modifier = Modifier.height(150.dp))
            }
        }
    }
}

@Composable
fun SettingsTopBar(onBackClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(Color.White)
                .clickable { onBackClick() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_caret_left),
                contentDescription = "Back",
                tint = Color.Black,
                modifier = Modifier.size(20.dp)
            )
        }
        Text(
            text = "Settings",
            fontWeight = FontWeight.ExtraBold,
            fontSize = 20.sp,
            color = Color.Black
        )
        Box(modifier = Modifier.size(36.dp)) // Spacer to keep title centered
    }
}

@Composable
fun UserProfileSection(
    userName: String = "Ahmed Elsayed",
    userEmail: String = "ahmed.elsayed@xpay.com",
    initials: String = "AE"
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White)
            .padding(16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Avatar Circle
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF111827)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initials,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = userName,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = userEmail,
                    fontSize = 12.sp,
                    color = Color.Gray
                )
            }
        }
    }
}

@Composable
fun SettingsSectionGroup(
    sectionTitle: String,
    features: List<Feature>,
    onFeatureClick: (Feature) -> Unit = {}
) {
    Column {
        Text(
            text = sectionTitle,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFF6B7280),
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Color.White)
        ) {
            Column {
                features.forEachIndexed { index, feature ->
                    FeatureRow(
                        feature = feature,
                        onClick = { onFeatureClick(feature) }
                    )
                    if (index < features.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            thickness = 0.5.dp,
                            color = Color(0xFFE5E7EB)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FeatureRow(
    feature: Feature,
    onClick: () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFF3F4F6)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(feature.iconId),
                    contentDescription = feature.title,
                    tint = Color.Black,
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Text(
                text = feature.title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = Color.Black
            )
        }

        feature.featureDetails?.let { statusText ->
            Text(
                text = statusText,
                fontSize = 13.sp,
                color = if (statusText == "Connected") Color(0xFF2ECC71) else Color(0xFF9CA3AF)
            )
        }
    }
}

@Composable
fun LogoutButton() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(CardSurfaceLight)
            .clickable { /* Action */ }
            .padding(vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Log Out",
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = DebitRed
        )
    }
}

@Preview(showBackground = true)
@Composable
fun SettingsScreenPreview() {
    XpayTheme {
        SettingsScreen()
    }
}

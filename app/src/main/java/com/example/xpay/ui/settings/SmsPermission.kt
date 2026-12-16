package com.example.xpay.ui.settings

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.xpay.R
import com.example.xpay.XpayApp
import com.example.xpay.data.sms.InboxScanner
import com.example.xpay.data.sms.ScanSummary
import com.example.xpay.ui.theme.DebitRed
import com.example.xpay.ui.theme.DebitRedBg
import com.example.xpay.ui.theme.IncomeGreenBg
import com.example.xpay.ui.theme.LightBg
import com.example.xpay.ui.theme.PrimaryButton
import com.example.xpay.ui.theme.TextPrimary
import com.example.xpay.ui.theme.TextSecondary
import com.example.xpay.ui.theme.XpayTheme
import kotlinx.coroutines.launch

data class SmsPermissionUiState(
    val hasReceiveSms: Boolean = false,
    val hasReadSms: Boolean = false,
    val isPermanentlyDenied: Boolean = false,
    val isScanning: Boolean = false,
    val scanSummary: ScanSummary? = null,
    val scanError: String? = null
) {
    val allGranted: Boolean get() = hasReceiveSms && hasReadSms
    val anyGranted: Boolean get() = hasReceiveSms || hasReadSms
}

@Composable
fun SmsConnection(
    modifier: Modifier = Modifier,
    onBackClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()

    var hasReceiveSms by remember {
        mutableStateOf(!isPreview && context.hasPermission(Manifest.permission.RECEIVE_SMS))
    }
    var hasReadSms by remember {
        mutableStateOf(!isPreview && context.hasPermission(Manifest.permission.READ_SMS))
    }
    var hasRequestedOnce by rememberSaveable { mutableStateOf(false) }
    var isPermanentlyDenied by remember { mutableStateOf(false) }
    var isScanning by remember { mutableStateOf(false) }
    var scanSummary by remember { mutableStateOf<ScanSummary?>(null) }
    var scanError by remember { mutableStateOf<String?>(null) }

    fun refreshPermissionState() {
        val receiveGranted = context.hasPermission(Manifest.permission.RECEIVE_SMS)
        val readGranted = context.hasPermission(Manifest.permission.READ_SMS)
        hasReceiveSms = receiveGranted
        hasReadSms = readGranted

        val activity = context.findActivity()
        isPermanentlyDenied = if (receiveGranted && readGranted) {
            false
        } else if (hasRequestedOnce && activity != null) {
            val receiveBlocked = !receiveGranted &&
                !ActivityCompat.shouldShowRequestPermissionRationale(
                    activity,
                    Manifest.permission.RECEIVE_SMS
                )
            val readBlocked = !readGranted &&
                !ActivityCompat.shouldShowRequestPermissionRationale(
                    activity,
                    Manifest.permission.READ_SMS
                )
            receiveBlocked || readBlocked
        } else {
            false
        }
    }

    if (!isPreview) {
        DisposableEffect(lifecycleOwner) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    refreshPermissionState()
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        hasRequestedOnce = true
        refreshPermissionState()
    }

    fun openAppSettings() {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null)
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun requestMissingPermissions() {
        val missing = buildList {
            if (!hasReceiveSms) add(Manifest.permission.RECEIVE_SMS)
            if (!hasReadSms) add(Manifest.permission.READ_SMS)
        }.toTypedArray()

        if (missing.isNotEmpty()) {
            permissionLauncher.launch(missing)
        }
    }

    fun scanInbox() {
        if (isScanning || !hasReadSms) return
        isScanning = true
        scanError = null

        coroutineScope.launch {
            try {
                val appDb = (context.applicationContext as XpayApp).database
                val summary = InboxScanner(context, appDb).scanInbox()
                scanSummary = summary
            } catch (_: SecurityException) {
                scanError = "SMS read permission is required to scan your inbox."
                refreshPermissionState()
            } catch (e: Exception) {
                scanError = e.localizedMessage ?: "Failed to scan SMS inbox."
            } finally {
                isScanning = false
            }
        }
    }

    SmsConnectionContent(
        modifier = modifier,
        uiState = SmsPermissionUiState(
            hasReceiveSms = hasReceiveSms,
            hasReadSms = hasReadSms,
            isPermanentlyDenied = isPermanentlyDenied,
            isScanning = isScanning,
            scanSummary = scanSummary,
            scanError = scanError
        ),
        onBackClick = onBackClick,
        onRequestPermissions = ::requestMissingPermissions,
        onOpenAppSettings = ::openAppSettings,
        onScanInbox = ::scanInbox
    )
}

@Composable
fun SmsConnectionContent(
    uiState: SmsPermissionUiState,
    modifier: Modifier = Modifier,
    onBackClick: () -> Unit = {},
    onRequestPermissions: () -> Unit = {},
    onOpenAppSettings: () -> Unit = {},
    onScanInbox: () -> Unit = {}
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(LightBg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            SmsPermissionTopBar(onBackClick = onBackClick)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(8.dp))

                SmsStatusHeroCard(uiState = uiState)

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = "Required Permissions",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF4B5563),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 4.dp, bottom = 8.dp)
                )

                PermissionsChecklistCard(uiState = uiState)

                if (!uiState.allGranted) {
                    Spacer(modifier = Modifier.height(16.dp))

                    if (uiState.isPermanentlyDenied) {
                        PermanentlyDeniedBanner()
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    Button(
                        onClick = {
                            if (uiState.isPermanentlyDenied) {
                                onOpenAppSettings()
                            } else {
                                onRequestPermissions()
                            }
                        },
                        modifier = Modifier
                            .widthIn(max = 320.dp)
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(28.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PrimaryButton,
                            contentColor = Color.White
                        )
                    ) {
                        Text(
                            text = if (uiState.isPermanentlyDenied) {
                                "Open App Settings"
                            } else {
                                "Allow SMS Access"
                            },
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (!uiState.isPermanentlyDenied) {
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = onOpenAppSettings,
                            modifier = Modifier
                                .widthIn(max = 320.dp)
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(28.dp)
                        ) {
                            Text(
                                text = "Manage in System Settings",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextPrimary
                            )
                        }
                    }
                }

                if (uiState.hasReadSms) {
                    Spacer(modifier = Modifier.height(20.dp))

                    Text(
                        text = "Inbox History",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF4B5563),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 4.dp, bottom = 8.dp)
                    )

                    InboxScanCard(
                        isScanning = uiState.isScanning,
                        scanSummary = uiState.scanSummary,
                        scanError = uiState.scanError,
                        onScanInbox = onScanInbox
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                SmsPrivacyNoteCard()

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun SmsPermissionTopBar(onBackClick: () -> Unit) {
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
            text = "SMS Sync",
            fontWeight = FontWeight.ExtraBold,
            fontSize = 20.sp,
            color = Color.Black
        )

        Box(modifier = Modifier.size(36.dp))
    }
}

@Composable
private fun SmsStatusHeroCard(uiState: SmsPermissionUiState) {
    val (badgeText, badgeBg, badgeTextColor) = when {
        uiState.allGranted -> Triple("Connected", Color(0xFFECFDF5), Color(0xFF065F46))
        uiState.anyGranted -> Triple("Partial", Color(0xFFFEF3C7), Color(0xFF92400E))
        else -> Triple("Not Connected", DebitRedBg, Color(0xFFB91C1C))
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White)
            .padding(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFFF3F4F6)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_sms),
                    contentDescription = "SMS Sync",
                    tint = TextPrimary,
                    modifier = Modifier.size(24.dp)
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(badgeBg)
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = badgeText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = badgeTextColor
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = if (uiState.allGranted) {
                "Automatic Bank SMS Sync Active"
            } else {
                "Connect Bank SMS Alerts"
            },
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = if (uiState.allGranted) {
                "Xpay listens for incoming bank alerts to log transactions, match cards, and refresh your balance automatically."
            } else {
                "Grant SMS permissions so Xpay can detect bank transaction alerts automatically and scan your inbox for past entries."
            },
            fontSize = 13.sp,
            lineHeight = 19.sp,
            color = TextSecondary
        )
    }
}

@Composable
private fun PermissionsChecklistCard(uiState: SmsPermissionUiState) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White)
    ) {
        PermissionStatusRow(
            title = "Receive Incoming SMS",
            description = "Automatically captures new bank transaction alerts in real time.",
            isGranted = uiState.hasReceiveSms
        )

        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 16.dp),
            color = Color(0xFFF3F4F6)
        )

        PermissionStatusRow(
            title = "Read SMS Inbox",
            description = "Allows scanning past bank messages to import missed transactions.",
            isGranted = uiState.hasReadSms
        )
    }
}

@Composable
private fun PermissionStatusRow(
    title: String,
    description: String,
    isGranted: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = description,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                color = TextSecondary
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(if (isGranted) IncomeGreenBg else DebitRedBg)
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text(
                text = if (isGranted) "Granted" else "Required",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (isGranted) Color(0xFF065F46) else Color(0xFFB91C1C)
            )
        }
    }
}

@Composable
private fun PermanentlyDeniedBanner() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(DebitRedBg)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_info),
            contentDescription = null,
            tint = Color(0xFFB91C1C),
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = "SMS permission was denied permanently. Open App Settings > Permissions > SMS to enable it.",
            fontSize = 12.sp,
            lineHeight = 17.sp,
            color = Color(0xFFB91C1C),
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun InboxScanCard(
    isScanning: Boolean,
    scanSummary: ScanSummary?,
    scanError: String?,
    onScanInbox: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White)
            .padding(16.dp)
    ) {
        Text(
            text = "Import Past Transactions",
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = "Scan your SMS inbox for previous bank alerts. Duplicate messages are skipped automatically.",
            fontSize = 12.sp,
            lineHeight = 18.sp,
            color = TextSecondary
        )

        if (scanSummary != null) {
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFFF9FAFB))
                    .padding(vertical = 12.dp, horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                ScanStatItem(label = "Scanned", value = scanSummary.totalScanned.toString())
                ScanStatItem(label = "Imported", value = scanSummary.importedCount.toString())
                ScanStatItem(label = "Duplicates", value = scanSummary.duplicateCount.toString())
            }

            if (scanSummary.unknownCardCount > 0) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "${scanSummary.unknownCardCount} bank alert(s) didn't match any linked card in Xpay.",
                    fontSize = 12.sp,
                    color = TextSecondary
                )
            }
        }

        if (scanError != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = scanError,
                fontSize = 12.sp,
                color = DebitRed,
                fontWeight = FontWeight.Medium
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Button(
            onClick = onScanInbox,
            enabled = !isScanning,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .widthIn(max = 320.dp)
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(24.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = PrimaryButton,
                contentColor = Color.White,
                disabledContainerColor = PrimaryButton.copy(alpha = 0.6f),
                disabledContentColor = Color.White
            )
        ) {
            if (isScanning) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = Color.White,
                    strokeWidth = 2.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Scanning Inbox...",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            } else {
                Text(
                    text = "Scan Inbox Now",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun ScanStatItem(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )
        Text(
            text = label,
            fontSize = 11.sp,
            color = TextSecondary
        )
    }
}

@Composable
private fun SmsPrivacyNoteCard() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFF3F4F6)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_lock),
                    contentDescription = null,
                    tint = TextPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "100% On-Device & Private",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "All SMS parsing runs locally on your phone. Verification codes and OTPs are automatically ignored.",
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = TextSecondary
                )
            }
        }
    }
}

internal fun Context.hasPermission(permission: String): Boolean {
    return ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Preview(showBackground = true)
@Composable
fun SmsConnectionNotGrantedPreview() {
    XpayTheme {
        SmsConnectionContent(
            uiState = SmsPermissionUiState(
                hasReceiveSms = false,
                hasReadSms = false
            )
        )
    }
}

@Preview(showBackground = true)
@Composable
fun SmsConnectionGrantedPreview() {
    XpayTheme {
        SmsConnectionContent(
            uiState = SmsPermissionUiState(
                hasReceiveSms = true,
                hasReadSms = true,
                scanSummary = ScanSummary(
                    totalScanned = 128,
                    importedCount = 14,
                    duplicateCount = 6,
                    unknownCardCount = 1
                )
            )
        )
    }
}

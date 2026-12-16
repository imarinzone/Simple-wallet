package com.example.ui.screens

import android.app.Activity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Nfc
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CardArtOnlineService
import com.example.data.CardBinLookupEngine
import com.example.data.CardEntity
import com.example.data.PaymentNetwork
import com.example.data.StackEntity
import com.example.data.StackPurpose
import com.example.nfc.NfcCardReaderManager
import com.example.nfc.NfcReadResult
import com.example.security.HapticsHelper
import com.example.ui.components.BinDetectionBanner
import com.example.ui.components.CreditCardItem
import com.example.ui.components.stackPurposeIcon

class NfcExpiryDateVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val trimmed = if (text.text.length >= 4) text.text.substring(0, 4) else text.text
        var out = ""
        for (i in trimmed.indices) {
            out += trimmed[i]
            if (i == 1 && trimmed.length > 2) out += "/"
        }

        val offsetTranslator = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                if (offset <= 1) return offset
                if (offset <= 4) return offset + 1
                return 5
            }

            override fun transformedToOriginal(offset: Int): Int {
                if (offset <= 2) return offset
                if (offset <= 5) return offset - 1
                return 4
            }
        }
        return TransformedText(AnnotatedString(out), offsetTranslator)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NfcScanScreen(
    onNavigateBack: () -> Unit,
    onCardSaved: (CardEntity) -> Unit,
    onNavigateToCameraScan: () -> Unit = {},
    isOnlineCardArtEnabled: Boolean = false,
    onEnableOnlineCardArt: () -> Unit = {},
    stacks: List<StackEntity> = emptyList(),
    initialStackId: Long = 1L,
    haptics: HapticsHelper? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val nfcManager = remember { NfcCardReaderManager(context) }

    var readResult by remember { mutableStateOf<NfcReadResult?>(null) }
    var detectedCard by remember { mutableStateOf<CardEntity?>(null) }
    var selectedStackId by remember(initialStackId) { mutableStateOf(initialStackId) }

    // Verification fields editable by user
    var cardTitle by remember { mutableStateOf("") }
    var rawCardNumber by remember { mutableStateOf("") }
    var cardholderName by remember { mutableStateOf("") }
    var rawExpiryDigits by remember { mutableStateOf("") }
    var cvv by remember { mutableStateOf("") }
    var bankOrIssuer by remember { mutableStateOf("") }
    var cardType by remember { mutableStateOf("VISA") }
    var cardArtUrl by remember { mutableStateOf("") }
    var hasUserSelectedNetwork by remember { mutableStateOf(false) }
    var hasUserEditedBank by remember { mutableStateOf(false) }
    var lastAutoFilledBank by remember { mutableStateOf("") }

    // Start real NFC hardware listener
    DisposableEffect(Unit) {
        if (activity != null) {
            nfcManager.startListening(activity) { result ->
                haptics?.success()
                readResult = result
                detectedCard = result.suggestedCard
                hasUserSelectedNetwork = false
                hasUserEditedBank = false
                lastAutoFilledBank = ""

                result.suggestedCard?.let { card ->
                    cardTitle = card.title
                    rawCardNumber = card.cardNumber.replace("\\s+".toRegex(), "")
                    cardholderName = card.cardholderName
                    rawExpiryDigits = card.expiryDate.filter { it.isDigit() }
                    val merged = CardBinLookupEngine.resolveWithNfcPrecedence(
                        existingNetwork = card.cardType,
                        existingBank = card.bankOrIssuer,
                        rawCardNumber = rawCardNumber,
                        isFromNfc = true
                    )
                    cardType = merged.network
                    bankOrIssuer = merged.bankOrIssuer
                    if (merged.filledBankFromBin) {
                        lastAutoFilledBank = merged.bankOrIssuer
                    }
                    if (isOnlineCardArtEnabled) {
                        val suggested = CardArtOnlineService.suggestArtForCard(
                            card.copy(cardType = cardType, bankOrIssuer = bankOrIssuer)
                        )
                        if (suggested != null) {
                            cardArtUrl = suggested.imageUrl
                            if (CardBinLookupEngine.isGenericNfcBank(bankOrIssuer)) {
                                bankOrIssuer = suggested.issuer
                            }
                            if (CardBinLookupEngine.isGenericNfcNetwork(cardType) && suggested.cardType.isNotBlank()) {
                                PaymentNetwork.fromKey(suggested.cardType)?.let {
                                    cardType = it.key
                                }
                            }
                        }
                    }
                }
            }
        }
        onDispose {
            if (activity != null) {
                nfcManager.stopListening(activity)
            }
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "nfcWaves")
    val waveScale by infiniteTransition.animateFloat(
        initialValue = 0.8f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave"
    )
    val waveAlpha by infiniteTransition.animateFloat(
        initialValue = 0.8f,
        targetValue = 0.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400),
            repeatMode = RepeatMode.Restart
        ),
        label = "alpha"
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Nfc,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "NFC Reader",
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    FilledTonalIconButton(
                        onClick = onNavigateToCameraScan,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.CameraAlt,
                            contentDescription = "Switch to Camera"
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(20.dp))

            // Material 3 Animated NFC Pulse Radar
            Box(
                modifier = Modifier.size(160.dp),
                contentAlignment = Alignment.Center
            ) {
                // Outer wave
                Box(
                    modifier = Modifier
                        .size((140 * waveScale).dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = waveAlpha))
                )

                // Middle ring
                Box(
                    modifier = Modifier
                        .size(118.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f))
                        .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f), CircleShape)
                )

                // Core NFC antenna sensor icon
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.primaryContainer
                                )
                            )
                        )
                        .border(3.dp, MaterialTheme.colorScheme.primary, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Sensors,
                        contentDescription = "NFC Sensor",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(46.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = if (detectedCard != null) "Card Detected" else "Hold card to back of phone",
                color = if (detectedCard != null) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.titleMedium
            )

            if (!nfcManager.isNfcEnabled) {
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Text(
                        text = "NFC is disabled in system settings",
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Display Detected Card with Verification & Editing
            AnimatedVisibility(visible = detectedCard != null) {
                if (detectedCard != null) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.extraLarge,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            Text(
                                text = "Preview",
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.labelLarge
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            // Dynamic live preview card
                            val previewExpiry = if (rawExpiryDigits.length >= 4) "${rawExpiryDigits.take(2)}/${rawExpiryDigits.drop(2)}"
                            else if (rawExpiryDigits.length >= 2) "${rawExpiryDigits.take(2)}/"
                            else rawExpiryDigits

                            CreditCardItem(
                                card = CardEntity(
                                    title = cardTitle.ifBlank { "${bankOrIssuer.ifBlank { cardType }} Card" },
                                    cardholderName = cardholderName.ifBlank { "CARDHOLDER" },
                                    cardNumber = rawCardNumber.ifBlank { "•••• •••• •••• ••••" },
                                    expiryDate = previewExpiry,
                                    cvv = cvv,
                                    cardType = cardType,
                                    bankOrIssuer = bankOrIssuer.ifBlank { "Contactless" },
                                    themeColorHex = detectedCard!!.themeColorHex,
                                    gradientEndHex = detectedCard!!.gradientEndHex,
                                    nfcTagUid = detectedCard!!.nfcTagUid,
                                    scannedVia = "NFC",
                                    cardArtUrl = cardArtUrl
                                ),
                                haptics = haptics
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            // Prompt to use Camera if PAN is restricted
                            if (rawCardNumber.isBlank() || readResult?.hasFullCardNumber == false) {
                                OutlinedButton(
                                    onClick = {
                                        haptics?.cardSelect()
                                        onNavigateToCameraScan()
                                    },
                                    modifier = Modifier.fillMaxWidth().height(48.dp),
                                    shape = MaterialTheme.shapes.medium
                                ) {
                                    Icon(imageVector = Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Scan with Camera for Full Number", style = MaterialTheme.typography.labelLarge)
                                }
                                Spacer(modifier = Modifier.height(14.dp))
                            }

                            OutlinedTextField(
                                value = cardTitle,
                                onValueChange = { cardTitle = it },
                                label = { Text("Card Label") },
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.medium,
                                singleLine = true
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            // Card Number input with PaymentCardVisualTransformation & strict NFC precedence BIN enrichment
                            OutlinedTextField(
                                value = rawCardNumber,
                                onValueChange = { input ->
                                    val clean = input.filter { it.isDigit() }.take(19)
                                    rawCardNumber = clean
                                    val effectiveExistingBank = if (bankOrIssuer == lastAutoFilledBank && lastAutoFilledBank.isNotBlank()) {
                                        ""
                                    } else {
                                        bankOrIssuer
                                    }
                                    val merged = CardBinLookupEngine.resolveWithNfcPrecedence(
                                        existingNetwork = cardType,
                                        existingBank = effectiveExistingBank,
                                        rawCardNumber = clean,
                                        isFromNfc = true
                                    )
                                    if (!hasUserSelectedNetwork && merged.filledNetworkFromBin) {
                                        cardType = merged.network
                                    }
                                    if (!hasUserEditedBank) {
                                        if (merged.filledBankFromBin) {
                                            bankOrIssuer = merged.bankOrIssuer
                                            lastAutoFilledBank = merged.bankOrIssuer
                                        } else if (bankOrIssuer == lastAutoFilledBank && lastAutoFilledBank.isNotBlank() && effectiveExistingBank.isBlank()) {
                                            bankOrIssuer = ""
                                            lastAutoFilledBank = ""
                                        }
                                    }
                                },
                                label = { Text("Card Number") },
                                placeholder = { Text("16-digit card number") },
                                visualTransformation = PaymentCardVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("nfc_card_number_input"),
                                shape = MaterialTheme.shapes.medium,
                                singleLine = true
                            )

                            val liveBinResult = remember(rawCardNumber) { CardBinLookupEngine.lookup(rawCardNumber) }
                            if (rawCardNumber.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                BinDetectionBanner(
                                    lookupResult = liveBinResult,
                                    isNfcOrigin = true
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "Payment Network",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.labelMedium
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    PaymentNetwork.entries.forEach { net ->
                                        val isSelected = cardType.equals(net.key, ignoreCase = true) ||
                                            (net == PaymentNetwork.DINERS && cardType.uppercase().contains("DINER"))
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = {
                                                haptics?.cardSelect()
                                                cardType = net.key
                                                hasUserSelectedNetwork = true
                                            },
                                            label = {
                                                Text(
                                                    text = net.displayName,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                                )
                                            },
                                            modifier = Modifier.testTag("nfc_network_chip_${net.key.lowercase()}"),
                                            shape = MaterialTheme.shapes.medium,
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            OutlinedTextField(
                                value = cardholderName,
                                onValueChange = { cardholderName = it.uppercase() },
                                label = { Text("Cardholder Name") },
                                placeholder = { Text("NAME ON CARD") },
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.medium,
                                singleLine = true
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = rawExpiryDigits,
                                    onValueChange = { input ->
                                        rawExpiryDigits = input.filter { it.isDigit() }.take(4)
                                    },
                                    label = { Text("Expiry (MM/YY)") },
                                    placeholder = { Text("MM/YY") },
                                    visualTransformation = NfcExpiryDateVisualTransformation(),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1.2f),
                                    shape = MaterialTheme.shapes.medium,
                                    singleLine = true
                                )

                                OutlinedTextField(
                                    value = cvv,
                                    onValueChange = { cvv = it.filter { c -> c.isDigit() }.take(4) },
                                    label = { Text("CVV (Optional)") },
                                    placeholder = { Text("•••") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(0.8f),
                                    shape = MaterialTheme.shapes.medium,
                                    singleLine = true
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            OutlinedTextField(
                                value = bankOrIssuer,
                                onValueChange = { input ->
                                    bankOrIssuer = input
                                    hasUserEditedBank = input.isNotBlank()
                                },
                                label = { Text("Bank / Issuer") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("nfc_bank_issuer_input"),
                                shape = MaterialTheme.shapes.medium,
                                singleLine = true
                            )

                            if (stacks.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "Save to Stack",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.labelMedium
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    stacks.forEachIndexed { index, stack ->
                                        val isSelected = selectedStackId == stack.id
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = {
                                                haptics?.cardSelect()
                                                selectedStackId = stack.id
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = stackPurposeIcon(StackPurpose.fromKey(stack.iconKey)),
                                                    contentDescription = null,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = "${index + 1} • ${stack.name}",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1
                                                )
                                            },
                                            modifier = Modifier.testTag("nfc_stack_chip_${index + 1}"),
                                            shape = MaterialTheme.shapes.medium,
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(20.dp))

                            Button(
                                onClick = {
                                    val finalExpiry = if (rawExpiryDigits.length >= 4) {
                                        "${rawExpiryDigits.take(2)}/${rawExpiryDigits.drop(2)}"
                                    } else rawExpiryDigits

                                    val finalCard = detectedCard!!.copy(
                                        title = cardTitle.ifBlank { "${bankOrIssuer.ifBlank { cardType }} Card" },
                                        cardNumber = rawCardNumber,
                                        cardholderName = cardholderName.uppercase(),
                                        expiryDate = finalExpiry,
                                        cvv = cvv,
                                        bankOrIssuer = bankOrIssuer.ifBlank { cardType },
                                        cardType = cardType,
                                        cardArtUrl = cardArtUrl,
                                        stackId = selectedStackId
                                    )
                                    haptics?.success()
                                    onCardSaved(finalCard)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp),
                                shape = MaterialTheme.shapes.medium,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                )
                            ) {
                                Icon(imageVector = Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Save Card",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(30.dp))
                }
            }
        }
    }
}

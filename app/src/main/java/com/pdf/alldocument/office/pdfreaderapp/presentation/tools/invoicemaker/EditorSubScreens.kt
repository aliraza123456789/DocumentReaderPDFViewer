package com.pdf.alldocument.office.pdfreaderapp.presentation.tools.invoicemaker

import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel

import android.app.DatePickerDialog
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import java.util.Calendar
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.rememberAsyncImagePainter
import com.pdf.alldocument.office.pdfreaderapp.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SubScreenScaffold(
    title: String,
    onBack: () -> Unit,
    saveEnabled: Boolean = true,
    onSave: (() -> Unit)? = null,
    actions: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit
) {
    Scaffold(
        containerColor = PageBg,
        topBar = {
            CenterAlignedTopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = PageBg),
                title = { Text(title, color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                },
                actions = {
                    actions()
                    if (onSave != null) {
                        Button(
                            enabled = saveEnabled,
                            onClick = onSave,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BrandPrimary,
                                disabledContainerColor = Color(0xFFD0D5DD)
                            ),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                            modifier = Modifier.padding(end = 12.dp).height(34.dp)
                        ) {
                            Text("Save", color = if (saveEnabled) Color.White else Color(0xFF7A8190), fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        }
                    }
                }
            )
        },
        content = content
    )
}

@Composable
private fun LabeledInputBox(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String = "Optional",
    required: Boolean = false,
    errorText: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    minLines: Int = 1,
    maxLength: Int? = null,
    modifier: Modifier = Modifier
) {
    val isError = !errorText.isNullOrBlank()
    Column(modifier = modifier.fillMaxWidth()) {
        Row {
            Text(label, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = if (isError) Color(0xFFFD5945) else TextPrimary)
            if (required) Text(" *", fontSize = 13.sp, color = Color(0xFFFD5945), fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, if (isError) Color(0xFFFD5945) else Color(0x1F090E36), RoundedCornerShape(8.dp))
                .background(Color.White, RoundedCornerShape(8.dp))
                .padding(horizontal = 12.dp, vertical = 12.dp)
        ) {
            if (value.isEmpty()) {
                Text(placeholder, fontSize = 15.sp, color = Color(0x66090E36))
            }
            BasicTextField(
                value = value,
                onValueChange = { if (maxLength == null || it.length <= maxLength) onValueChange(it) },
                textStyle = TextStyle(fontSize = 15.sp, color = if (isError) Color(0xFFFD5945) else TextPrimary),
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                minLines = minLines,
                singleLine = minLines == 1,
                modifier = Modifier.fillMaxWidth()
            )
            if (maxLength != null) {
                Text(
                    "${value.length}/$maxLength",
                    fontSize = 11.sp,
                    color = TextSecondary,
                    modifier = Modifier.align(Alignment.BottomEnd)
                )
            }
        }
        if (isError) {
            Spacer(Modifier.height(4.dp))
            Text(errorText, fontSize = 12.sp, color = Color(0xFFFD5945))
        }
    }
}

@Composable
private fun LabeledSelectorBox(
    label: String,
    value: String,
    required: Boolean = false,
    onClick: () -> Unit = {}
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row {
            Text(label, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = TextPrimary)
            if (required) Text(" *", fontSize = 13.sp, color = Color(0xFFFD5945), fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color(0x1F090E36), RoundedCornerShape(8.dp))
                .clickable(onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(value, fontSize = 15.sp, color = TextPrimary)
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(18.dp))
        }
    }
}

// 1. Invoice Info Screen (matches Screenshot 1)
@Composable
fun InvoiceInfoScreen(viewModel: DocumentEditorViewModel, onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var num by remember(state.documentNumber) { mutableStateOf(state.documentNumber) }
    var docTitle by remember(state.documentTitle, state.type) {
        mutableStateOf(state.documentTitle.ifBlank { state.type.label.uppercase() })
    }
    var po by remember(state.poNumber) { mutableStateOf(state.poNumber) }
    var issueMillis by remember(state.issueDateMillis) { mutableStateOf(state.issueDateMillis) }
    var dueMillis by remember(state.dueDateMillis) { mutableStateOf(state.dueDateMillis) }

    fun openDatePicker(initialMillis: Long, onPicked: (Long) -> Unit) {
        val cal = Calendar.getInstance().apply { timeInMillis = initialMillis }
        DatePickerDialog(
            context,
            { _, year, month, day ->
                val picked = Calendar.getInstance().apply {
                    set(year, month, day, 12, 0, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                onPicked(picked.timeInMillis)
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    SubScreenScaffold(
        title = "${state.type.label} Info",
        onBack = onBack,
        saveEnabled = num.isNotBlank(),
        onSave = {
            viewModel.updateNumber(num.trim(), po.trim(), docTitle.trim())
            viewModel.updateDates(issueMillis, dueMillis)
            onBack()
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(color = CardBg, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    LabeledInputBox("${state.type.label} Number", num, { num = it }, placeholder = "INV0001", required = true)
                    LabeledInputBox("${state.type.label} Title", docTitle, { docTitle = it }, placeholder = "INVOICE")
                    LabeledInputBox("P.O. Number", po, { po = it }, placeholder = "Optional")
                }
            }
            Surface(color = CardBg, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    LabeledSelectorBox("Created On", InvoiceCalculator.formatDate(issueMillis), required = true) {
                        openDatePicker(issueMillis) { issueMillis = it }
                    }
                    LabeledSelectorBox("Due Terms", "Due on ${InvoiceCalculator.formatDate(dueMillis)}") {
                        openDatePicker(dueMillis) { dueMillis = it }
                    }
                }
            }
        }
    }
}

// 2. Business Info Screen (matches Screenshots 2 & 3)
@Composable
fun BusinessInfoScreen(viewModel: DocumentEditorViewModel, onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var name by remember(state.businessName) { mutableStateOf(state.businessName) }
    var phone by remember(state.businessPhone) { mutableStateOf(state.businessPhone) }
    var email by remember(state.businessEmail) { mutableStateOf(state.businessEmail) }
    var website by remember(state.businessWebsite) { mutableStateOf(state.businessWebsite) }
    var address1 by remember(state.businessAddress) { mutableStateOf(state.businessAddress) }
    var address2 by remember { mutableStateOf("") }
    var taxName by remember(state.businessTaxName) { mutableStateOf(state.businessTaxName) }
    var taxNumber by remember(state.businessTaxNumber) { mutableStateOf(state.businessTaxNumber) }
    var licenseNumber by remember(state.businessLicenseNumber) { mutableStateOf(state.businessLicenseNumber) }
    var showMore by remember { mutableStateOf(false) }
    var logoUri by remember(state.businessLogoPath) { mutableStateOf(state.businessLogoPath) }
    var nameError by remember { mutableStateOf<String?>(null) }
    var emailError by remember { mutableStateOf<String?>(null) }

    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) logoUri = uri.toString()
    }

    SubScreenScaffold(
        title = "Business Info",
        onBack = onBack,
        saveEnabled = true,
        onSave = {
            nameError = if (name.isBlank()) "Business name cannot be empty" else null
            emailError = if (!InputValidators.isValidEmailOrEmpty(email)) "Invalid email address" else null
            if (nameError == null && emailError == null) {
                val fullAddr = listOf(address1, address2).filter { it.isNotBlank() }.joinToString(", ")
                viewModel.saveBusinessAndApply(
                    name = name.trim(),
                    email = email.trim(),
                    phone = phone.trim(),
                    address = fullAddr,
                    website = website.trim(),
                    taxName = taxName.trim(),
                    taxNumber = taxNumber.trim(),
                    licenseNumber = licenseNumber.trim(),
                    logoPath = logoUri
                )
                onBack()
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = CardBg,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().clickable { logoPicker.launch("image/*") }
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(color = OverviewCardBg, shape = RoundedCornerShape(10.dp), modifier = Modifier.size(52.dp)) {
                        if (logoUri != null) {
                            Image(painter = rememberAsyncImagePainter(logoUri), contentDescription = "Logo", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp)))
                        } else {
                            Box(contentAlignment = Alignment.Center) {
                                Image(androidx.compose.ui.res.painterResource(R.drawable.ic_input_from), contentDescription = null, modifier = Modifier.size(26.dp))
                            }
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Business Logo", fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = TextPrimary)
                        Text("Tap to upload logo", fontSize = 13.sp, color = TextSecondary)
                    }
                }
            }

            Surface(color = CardBg, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    LabeledInputBox("Name", name, { name = it; nameError = null }, placeholder = "Enter Business Name", required = true, errorText = nameError)
                    LabeledInputBox("Phone", phone, { phone = InputValidators.filterPhone(it) }, placeholder = "Optional", keyboardType = KeyboardType.Phone)
                    LabeledInputBox("Email", email, { email = it; emailError = null }, placeholder = "Optional", errorText = emailError, keyboardType = KeyboardType.Email)
                }
            }

            AnimatedVisibility(visible = showMore) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(color = CardBg, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            LabeledInputBox("Website", website, { website = it }, placeholder = "Optional")
                        }
                    }
                    Surface(color = CardBg, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Address", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = TextPrimary)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, Color(0x1F090E36), RoundedCornerShape(8.dp))
                            ) {
                                BasicTextField(
                                    value = address1,
                                    onValueChange = { address1 = it },
                                    textStyle = TextStyle(fontSize = 15.sp, color = TextPrimary),
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    decorationBox = { inner -> if (address1.isEmpty()) Text("Address Line 1", color = Color(0x66090E36)); inner() }
                                )
                                HorizontalDivider(color = Border10)
                                BasicTextField(
                                    value = address2,
                                    onValueChange = { address2 = it },
                                    textStyle = TextStyle(fontSize = 15.sp, color = TextPrimary),
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    decorationBox = { inner -> if (address2.isEmpty()) Text("Address Line 2", color = Color(0x66090E36)); inner() }
                                )
                            }
                        }
                    }
                    Surface(color = CardBg, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            LabeledInputBox("Tax Registration Name", taxName, { taxName = it })
                            LabeledInputBox("Tax Registration Number", taxNumber, { taxNumber = it })
                            LabeledInputBox("License Number", licenseNumber, { licenseNumber = it })
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showMore = !showMore }
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(if (showMore) "Show Less Fields" else "Show More Fields", fontSize = 14.sp, color = TextPrimary, fontWeight = FontWeight.Medium)
                Icon(if (showMore) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown, contentDescription = null, tint = TextPrimary)
            }
        }
    }
}

// 3. Add / Create Client Screen (matches Screenshots 4 & 5)
@Composable
fun AddClientScreen(viewModel: DocumentEditorViewModel, onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    var showCreate by remember { mutableStateOf(state.savedClients.isEmpty()) }

    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var billAddr1 by remember { mutableStateOf("") }
    var billAddr2 by remember { mutableStateOf("") }
    var shipAddr1 by remember { mutableStateOf("") }
    var shipAddr2 by remember { mutableStateOf("") }
    var taxName by remember { mutableStateOf("") }
    var taxNumber by remember { mutableStateOf("") }
    var licenseNumber by remember { mutableStateOf("") }
    var clientDetail by remember { mutableStateOf("") }
    var showMore by remember { mutableStateOf(false) }
    var nameError by remember { mutableStateOf<String?>(null) }
    var emailError by remember { mutableStateOf<String?>(null) }

    val filtered = remember(state.savedClients, query) {
        state.savedClients.filter { query.isBlank() || it.name.contains(query, true) || it.email.contains(query, true) }
    }

    SubScreenScaffold(
        title = if (showCreate) "Create Client" else "Select Client",
        onBack = { if (showCreate && state.savedClients.isNotEmpty()) showCreate = false else onBack() },
        saveEnabled = name.isNotBlank(),
        onSave = if (showCreate) {
            {
                nameError = if (name.isBlank()) "Client name cannot be empty" else null
                emailError = if (!InputValidators.isValidEmailOrEmpty(email)) "Invalid email address" else null
                if (nameError == null && emailError == null) {
                    val fullAddr = listOf(billAddr1, billAddr2).filter { it.isNotBlank() }.joinToString(", ")
                    val shipAddr = listOf(shipAddr1, shipAddr2).filter { it.isNotBlank() }.joinToString(", ")
                    viewModel.saveClientAndSelect(
                        name = name.trim(),
                        email = email.trim(),
                        phone = phone.trim(),
                        address = fullAddr,
                        shippingAddress = shipAddr,
                        taxName = taxName.trim(),
                        taxNumber = taxNumber.trim(),
                        licenseNumber = licenseNumber.trim(),
                        notes = clientDetail.trim()
                    )
                    onBack()
                }
            }
        } else null,
        actions = {
            if (!showCreate) {
                IconButton(onClick = { showCreate = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Create Client", tint = BrandPrimary)
                }
            }
        }
    ) { padding ->
        if (showCreate) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Surface(
                        color = CardBg,
                        shape = RoundedCornerShape(24.dp),
                        border = BorderStroke(1.dp, Border10),
                        modifier = Modifier.clickable { }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Image(androidx.compose.ui.res.painterResource(R.drawable.ic_input_bill_to), contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Import from contacts", color = BrandPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }

                Surface(color = CardBg, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        LabeledInputBox("Name", name, { name = it; nameError = null }, placeholder = "Enter Client Name Here", required = true, errorText = nameError)
                        LabeledInputBox("Phone", phone, { phone = InputValidators.filterPhone(it) }, placeholder = "Optional", keyboardType = KeyboardType.Phone)
                        LabeledInputBox("Email", email, { email = it; emailError = null }, placeholder = "Optional", errorText = emailError, keyboardType = KeyboardType.Email)
                    }
                }

                Surface(color = CardBg, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Billing Address", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = TextPrimary)
                        Column(modifier = Modifier.fillMaxWidth().border(1.dp, Color(0x1F090E36), RoundedCornerShape(8.dp))) {
                            BasicTextField(
                                value = billAddr1,
                                onValueChange = { billAddr1 = it },
                                textStyle = TextStyle(fontSize = 15.sp, color = TextPrimary),
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                decorationBox = { inner -> if (billAddr1.isEmpty()) Text("Optional", color = Color(0x66090E36)); inner() }
                            )
                            HorizontalDivider(color = Border10)
                            BasicTextField(
                                value = billAddr2,
                                onValueChange = { billAddr2 = it },
                                textStyle = TextStyle(fontSize = 15.sp, color = TextPrimary),
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                decorationBox = { inner -> if (billAddr2.isEmpty()) Text("Optional", color = Color(0x66090E36)); inner() }
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = showMore) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Surface(color = CardBg, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Shipping Address", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = TextPrimary)
                                Column(modifier = Modifier.fillMaxWidth().border(1.dp, Color(0x1F090E36), RoundedCornerShape(8.dp))) {
                                    BasicTextField(
                                        value = shipAddr1,
                                        onValueChange = { shipAddr1 = it },
                                        textStyle = TextStyle(fontSize = 15.sp, color = TextPrimary),
                                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                                        decorationBox = { inner -> if (shipAddr1.isEmpty()) Text("Optional", color = Color(0x66090E36)); inner() }
                                    )
                                    HorizontalDivider(color = Border10)
                                    BasicTextField(
                                        value = shipAddr2,
                                        onValueChange = { shipAddr2 = it },
                                        textStyle = TextStyle(fontSize = 15.sp, color = TextPrimary),
                                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                                        decorationBox = { inner -> if (shipAddr2.isEmpty()) Text("Optional", color = Color(0x66090E36)); inner() }
                                    )
                                }
                            }
                        }
                        Surface(color = CardBg, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                LabeledInputBox("Tax Registration Name", taxName, { taxName = it })
                                LabeledInputBox("Tax Registration Number", taxNumber, { taxNumber = it })
                                LabeledInputBox("License Number", licenseNumber, { licenseNumber = it })
                            }
                        }
                        Surface(color = CardBg, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                LabeledInputBox("Client Detail (Not Shown on Invoice)", clientDetail, { clientDetail = it }, placeholder = "Details", minLines = 4, maxLength = 1000)
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth().clickable { showMore = !showMore }.padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(if (showMore) "Show Less Fields" else "Show More Fields", fontSize = 14.sp, color = TextPrimary, fontWeight = FontWeight.Medium)
                    Icon(if (showMore) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown, contentDescription = null, tint = TextPrimary)
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize().padding(padding)) {
                Surface(
                    color = CardBg,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).clickable { showCreate = true }
                ) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = BrandPrimary)
                        Spacer(Modifier.width(10.dp))
                        Text("Create Client", color = BrandPrimary, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                    }
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search clients...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                    singleLine = true
                )
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(filtered, key = { it.id }) { client ->
                        Surface(
                            color = CardBg,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().clickable {
                                viewModel.selectClient(client)
                                onBack()
                            }
                        ) {
                            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(client.name, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextPrimary)
                                    if (client.email.isNotBlank()) Text(client.email, fontSize = 13.sp, color = TextSecondary)
                                }
                                if (client.id == state.clientId) Icon(Icons.Default.Check, contentDescription = null, tint = BrandPrimary)
                            }
                        }
                    }
                }
            }
        }
    }
}

// 4. Add Items & Create Item Screen (matches Screenshots 6 & 7)
@Composable
fun AddItemsScreen(viewModel: DocumentEditorViewModel, onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    var showSearch by remember { mutableStateOf(false) }
    var showCreate by remember { mutableStateOf(false) }

    var name by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var qty by remember { mutableStateOf("1") }
    var unit by remember { mutableStateOf("") }
    var disc by remember { mutableStateOf("0") }
    var tax by remember { mutableStateOf("0") }

    val filtered = remember(state.savedItems, query) {
        state.savedItems.filter { query.isBlank() || it.name.contains(query, true) }
    }

    SubScreenScaffold(
        title = if (showCreate) "Create Item" else "Add Items",
        onBack = { if (showCreate) showCreate = false else onBack() },
        saveEnabled = name.isNotBlank(),
        onSave = if (showCreate) {
            {
                viewModel.saveItemAndAdd(
                    name = name.trim(),
                    desc = desc.trim(),
                    qty = qty.toDoubleOrNull() ?: 1.0,
                    unit = unit.trim(),
                    price = price.toDoubleOrNull() ?: 0.0,
                    taxRate = tax.toDoubleOrNull() ?: 0.0,
                    discountPct = disc.toDoubleOrNull() ?: 0.0
                )
                onBack()
            }
        } else null,
        actions = {
            if (!showCreate) {
                IconButton(onClick = { showSearch = !showSearch; if (!showSearch) query = "" }) {
                    Icon(if (showSearch) Icons.Default.Close else Icons.Default.Search, contentDescription = "Search", tint = TextPrimary)
                }
            }
        }
    ) { padding ->
        if (showCreate) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(color = CardBg, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        LabeledInputBox("Item Name", name, { name = it }, placeholder = "Enter Item Name Here", required = true)
                        LabeledInputBox("Description", desc, { desc = it }, placeholder = "Add item description or note", minLines = 3, maxLength = 1000)
                    }
                }
                Surface(color = CardBg, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        LabeledInputBox("Price", price, { price = InputValidators.filterDecimal(it) }, placeholder = "${state.currencySymbol}0.00", required = true, keyboardType = KeyboardType.Decimal, modifier = Modifier.weight(1f))
                        LabeledInputBox("Quantity", qty, { qty = InputValidators.filterDecimal(it) }, placeholder = "1", keyboardType = KeyboardType.Decimal, modifier = Modifier.weight(1f))
                    }
                }
                Surface(color = CardBg, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        LabeledInputBox("Unit of Measure", unit, { unit = it }, placeholder = "Optional")
                    }
                }
                Surface(color = CardBg, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        LabeledInputBox("Discount (%)", disc, { disc = InputValidators.filterDecimal(it) }, placeholder = "0", keyboardType = KeyboardType.Decimal)
                        LabeledInputBox("Tax Rate (%)", tax, { tax = InputValidators.filterDecimal(it) }, placeholder = "0%", keyboardType = KeyboardType.Decimal)
                    }
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize().padding(padding)) {
                Surface(
                    color = CardBg,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp).clickable { showCreate = true }
                ) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = BrandPrimary)
                        Spacer(Modifier.width(10.dp))
                        Text("Create Item", color = BrandPrimary, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                    }
                }

                if (showSearch) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Search items...") },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                        singleLine = true
                    )
                }

                if (filtered.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No items", color = TextSecondary, fontSize = 16.sp)
                    }
                } else {
                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(filtered, key = { it.id }) { item ->
                            Surface(
                                color = CardBg,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().clickable {
                                    viewModel.addOrUpdateLineItem(
                                        InvoiceLineItem(name = item.name, description = item.description, quantity = 1.0, unit = item.unit, unitPrice = item.unitPrice, taxRate = item.defaultTaxRate)
                                    )
                                    onBack()
                                }
                            ) {
                                Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.name, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextPrimary)
                                        if (item.description.isNotBlank()) Text(item.description, fontSize = 13.sp, color = TextSecondary)
                                    }
                                    Text(InvoiceCalculator.formatMoney(item.unitPrice, state.currencySymbol), fontWeight = FontWeight.SemiBold, color = BrandPrimary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// 5. Tax Screen
@Composable
fun AddTaxScreen(viewModel: DocumentEditorViewModel, onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var label by remember(state.taxLabel) { mutableStateOf(state.taxLabel) }
    var rate by remember(state.globalTaxRate) { mutableStateOf(state.globalTaxRate.toString()) }

    SubScreenScaffold(
        title = "Tax",
        onBack = onBack,
        onSave = {
            viewModel.updateTax(label.ifBlank { "Tax" }, rate.toDoubleOrNull() ?: 0.0)
            onBack()
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            Surface(color = CardBg, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    LabeledInputBox("Tax Name", label, { label = it }, placeholder = "VAT / GST / Tax")
                    LabeledInputBox("Rate (%)", rate, { rate = InputValidators.filterDecimal(it) }, placeholder = "0", keyboardType = KeyboardType.Decimal)
                }
            }
        }
    }
}

// 6. Payments Screen
@Composable
fun AddPaymentsScreen(viewModel: DocumentEditorViewModel, onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var amount by remember { mutableStateOf(state.totals.balanceDue.toString()) }
    var method by remember { mutableStateOf("Bank Transfer") }

    SubScreenScaffold(
        title = "Payments",
        onBack = onBack,
        onSave = {
            val v = amount.toDoubleOrNull() ?: 0.0
            if (v > 0) viewModel.addPayment(v, method)
            onBack()
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(color = CardBg, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    LabeledInputBox("Payment Amount (${state.currencySymbol})", amount, { amount = InputValidators.filterDecimal(it) }, keyboardType = KeyboardType.Decimal)
                    LabeledInputBox("Payment Method", method, { method = it })
                }
            }
            if (state.payments.isNotEmpty()) {
                Surface(color = CardBg, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Recorded Payments", fontWeight = FontWeight.Bold, color = TextPrimary)
                        state.payments.forEach { p ->
                            HorizontalDivider(color = Border10)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${p.method} â€¢ ${InvoiceCalculator.formatDate(p.dateMillis)}", color = TextSecondary, fontSize = 14.sp)
                                Text(InvoiceCalculator.formatMoney(p.amount, state.currencySymbol), fontWeight = FontWeight.SemiBold, color = TextPrimary)
                            }
                        }
                    }
                }
            }
        }
    }
}

// 7. Payment Method Screen
@Composable
fun PaymentMethodScreen(viewModel: DocumentEditorViewModel, onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var method by remember(state.paymentMethod) { mutableStateOf(state.paymentMethod) }

    SubScreenScaffold(
        title = "Payment Method",
        onBack = onBack,
        onSave = {
            viewModel.updatePaymentMethod(method)
            onBack()
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(color = CardBg, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Bank Transfer", "PayPal", "Cash", "Card").forEach { preset ->
                            FilterChip(selected = method == preset, onClick = { method = preset }, label = { Text(preset) })
                        }
                    }
                    LabeledInputBox("Payment Instructions", method, { method = it }, placeholder = "Enter bank / payment details", minLines = 3)
                }
            }
        }
    }
}

// 8. Terms & Notes Screen
@Composable
fun TermsNotesScreen(viewModel: DocumentEditorViewModel, onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var terms by remember(state.terms) { mutableStateOf(state.terms) }
    var notes by remember(state.notes) { mutableStateOf(state.notes) }

    SubScreenScaffold(
        title = "Terms & Notes",
        onBack = onBack,
        onSave = {
            viewModel.updateNotesAndTerms(notes, terms)
            onBack()
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(color = CardBg, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    LabeledInputBox("Terms & Conditions", terms, { terms = it }, placeholder = "Payment due within 7 days", minLines = 3)
                    LabeledInputBox("Notes", notes, { notes = it }, placeholder = "Thank you for your business!", minLines = 3)
                }
            }
        }
    }
}


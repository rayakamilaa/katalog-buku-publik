package com.kelompok.katalogbukupublik

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.kelompok.katalogbukupublik.data.model.BarcodeSearchResult
import com.kelompok.katalogbukupublik.data.model.BookDetail
import com.kelompok.katalogbukupublik.data.repository.BookRepository
import com.kelompok.katalogbukupublik.ui.CameraScannerView
import com.kelompok.katalogbukupublik.util.HistoryManager
import kotlinx.coroutines.launch

data class Book(
    val id: Int,
    val title: String,
    val author: String,
    val year: String,
    val editions: String,
    val isbn: String,
    val coverUrl: String,
    val language: String = "Indonesia / English",
    val format: String = "Ebook & Cetak",
    val synopsis: String = "Laskar Pelangi mengisahkan perjuangan sepuluh anak di Belitong dalam mempertahankan hak mereka untuk belajar di sekolah sederhana SD Muhammadiyah Gantong."
)

fun com.kelompok.katalogbukupublik.data.model.Book.toUiBook(): Book {
    val cleanKey = key?.removePrefix("/works/")?.removePrefix("/") ?: ""
    val cover = when {
        coverId != null && coverId > 0 -> "https://covers.openlibrary.org/b/id/$coverId-M.jpg"
        !coverEditionKey.isNullOrBlank() -> "https://covers.openlibrary.org/b/olid/$coverEditionKey-M.jpg"
        !editionKeys.isNullOrEmpty() -> "https://covers.openlibrary.org/b/olid/${editionKeys.first()}-M.jpg"
        !isbns.isNullOrEmpty() -> "https://covers.openlibrary.org/b/isbn/${isbns.first()}-M.jpg"
        else -> "https://covers.openlibrary.org/b/id/10521270-M.jpg"
    }

    return Book(
        id = cleanKey.hashCode(),
        title = title ?: "Tanpa Judul",
        author = if (!authors.isNullOrEmpty()) authors.joinToString(", ") else "Penulis tidak diketahui",
        year = firstPublishYear?.toString() ?: "-",
        editions = if (editionCount != null && editionCount > 0) "$editionCount Edisi" else "1 Edisi",
        isbn = coverEditionKey ?: editionKeys?.firstOrNull() ?: isbns?.firstOrNull() ?: cleanKey,
        coverUrl = cover,
        language = if (!languages.isNullOrEmpty()) languages.joinToString(", ") else "Tidak tersedia",
        format = if (!physicalFormats.isNullOrEmpty()) physicalFormats.first() else "Tidak tersedia",
        synopsis = "Informasi sinopsis belum tersedia"
    )
}

fun BookDetail.toUiBook(): Book {
    return Book(
        id = key?.hashCode() ?: 0,
        title = title,
        author = authorsFormatted,
        year = firstPublishYear?.toString() ?: "-",
        editions = if (editionCount > 0) "$editionCount Edisi" else "1 Edisi",
        isbn = key?.removePrefix("/works/")?.removePrefix("/books/") ?: "-",
        coverUrl = coverUrl ?: "https://covers.openlibrary.org/b/id/10521270-M.jpg",
        language = language,
        format = publishFormat,
        synopsis = description
    )
}

sealed class Screen {
    object Splash : Screen()
    object Catalog : Screen()
    data class Detail(val book: Book) : Screen()
    object GuideHistory : Screen()
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color(0xFF0F1420)
                ) {
                    BiblioApp()
                }
            }
        }
    }
}

@Composable
fun BiblioApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val bookRepository = remember { BookRepository() }
    val historyManager = remember { HistoryManager(context) }

    var currentScreen by remember { mutableStateOf<Screen>(Screen.Splash) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Semua") }

    var booksState by remember { mutableStateOf<List<Book>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var scanHistory by remember { mutableStateOf(historyManager.getScanHistory()) }
    var isCameraActive by remember { mutableStateOf(false) }
    var isProcessingScan by remember { mutableStateOf(false) }
    var lastScannedBarcode by remember { mutableStateOf("") }

    var isCameraPermissionGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        isCameraPermissionGranted = isGranted
        if (isGranted) {
            isCameraActive = true
            Toast.makeText(
                context,
                "Izin kamera diberikan. Kamera aktif untuk memindai ISBN.",
                Toast.LENGTH_SHORT
            ).show()
        } else {
            isCameraActive = false
            Toast.makeText(
                context,
                "Izin kamera ditolak. Akses kamera diperlukan untuk memindai barcode ISBN.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    fun requestCameraPermission() {
        val permissionCheck = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        )
        if (permissionCheck == PackageManager.PERMISSION_GRANTED) {
            isCameraPermissionGranted = true
            isCameraActive = true
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    fun loadInitialCatalog() {
        isLoading = true
        errorMessage = null
        scope.launch {
            val result = bookRepository.searchBooks("Indonesia")
            result.fold(
                onSuccess = { apiBooks ->
                    isLoading = false
                    if (apiBooks.isEmpty()) {
                        errorMessage = "Tidak ada buku ditemukan di katalog."
                    } else {
                        booksState = apiBooks.map { it.toUiBook() }
                    }
                },
                onFailure = {
                    isLoading = false
                    errorMessage = "Gagal memuat katalog dari Open Library API."
                }
            )
        }
    }

    fun performSearch(query: String) {
        if (query.isBlank()) {
            loadInitialCatalog()
            return
        }
        isLoading = true
        errorMessage = null
        historyManager.saveSearchQuery(query)
        scope.launch {
            val result = bookRepository.searchBooks(query)
            result.fold(
                onSuccess = { apiBooks ->
                    isLoading = false
                    if (apiBooks.isEmpty()) {
                        booksState = emptyList()
                        errorMessage = "Buku dengan kata kunci '$query' tidak ditemukan."
                    } else {
                        booksState = apiBooks.map { it.toUiBook() }
                    }
                },
                onFailure = {
                    isLoading = false
                    errorMessage = "Gagal terhubung ke Open Library API."
                }
            )
        }
    }

    fun handleBarcodeScan(rawBarcode: String) {
        if (isProcessingScan || rawBarcode == lastScannedBarcode) return
        isProcessingScan = true
        lastScannedBarcode = rawBarcode

        scope.launch {
            val scanResult = bookRepository.processBarcodeScan(rawBarcode)
            isProcessingScan = false

            when (scanResult) {
                is BarcodeSearchResult.Success -> {
                    val uiBook = scanResult.bookDetail.toUiBook()
                    val newItem = ScanHistoryItem(
                        book = uiBook,
                        timeAgo = "Baru saja",
                        isbn = scanResult.isbn
                    )
                    scanHistory = historyManager.addScanHistoryItem(newItem)
                    isCameraActive = false
                    currentScreen = Screen.Detail(uiBook)
                    Toast.makeText(context, "Buku '${uiBook.title}' ditemukan!", Toast.LENGTH_SHORT).show()
                }
                is BarcodeSearchResult.NotFound -> {
                    Toast.makeText(context, scanResult.message, Toast.LENGTH_LONG).show()
                }
                is BarcodeSearchResult.InvalidIsbn -> {
                    Toast.makeText(context, scanResult.message, Toast.LENGTH_SHORT).show()
                }
                is BarcodeSearchResult.Error -> {
                    Toast.makeText(context, scanResult.message, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        loadInitialCatalog()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (val screen = currentScreen) {
            is Screen.Splash -> {
                SplashScreen(onStartClick = { currentScreen = Screen.Catalog })
            }
            is Screen.Catalog -> {
                BiblioCatalogScreen(
                    searchQuery = searchQuery,
                    onQueryChange = { searchQuery = it },
                    selectedCategory = selectedCategory,
                    onCategorySelect = { selectedCategory = it },
                    books = booksState,
                    isLoading = isLoading,
                    errorMessage = errorMessage,
                    onSearchSubmit = { performSearch(searchQuery) },
                    onBookClick = { book ->
                        scope.launch {
                            val dummyApiBook = com.kelompok.katalogbukupublik.data.model.Book(
                                key = if (book.isbn.startsWith("OL")) "/works/${book.isbn}" else "/works/OL${book.id}W",
                                title = book.title,
                                authors = listOf(book.author),
                                coverId = null
                            )
                            val detailRes = bookRepository.getBookDetail(dummyApiBook)
                            val enrichedUiBook = detailRes.getOrNull()?.toUiBook() ?: book
                            currentScreen = Screen.Detail(enrichedUiBook)
                        }
                    },
                    onGuideClick = { currentScreen = Screen.GuideHistory },
                    activeTab = "Cari Buku",
                    onTabSelect = { tab ->
                        if (tab == "Scan ISBN") {
                            requestCameraPermission()
                            currentScreen = Screen.GuideHistory
                        } else if (tab == "Panduan & Riwayat") {
                            currentScreen = Screen.GuideHistory
                        }
                    }
                )
            }
            is Screen.Detail -> {
                BiblioDetailScreen(
                    book = screen.book,
                    onBackClick = { currentScreen = Screen.Catalog }
                )
            }
            is Screen.GuideHistory -> {
                BiblioGuideHistoryScreen(
                    historyItems = scanHistory,
                    isCameraActive = isCameraActive,
                    onCloseCamera = { isCameraActive = false },
                    onBarcodeScanned = { rawBarcode -> handleBarcodeScan(rawBarcode) },
                    onBackClick = { currentScreen = Screen.Catalog },
                    onBookDetailClick = { book -> currentScreen = Screen.Detail(book) },
                    onClearAll = {
                        historyManager.clearScanHistory()
                        scanHistory = emptyList()
                    },
                    activeTab = "Scan & Panduan",
                    onTabSelect = { tab ->
                        if (tab == "Cari Buku") {
                            currentScreen = Screen.Catalog
                        } else if (tab == "Scan ISBN") {
                            requestCameraPermission()
                        }
                    },
                    onRequestCameraPermission = { requestCameraPermission() }
                )
            }
        }
    }
}

data class ScanHistoryItem(
    val book: Book,
    val timeAgo: String,
    val isbn: String
)

// Logo Composable
@Composable
fun BiblioLogo(modifier: Modifier = Modifier, size: Dp = 44.dp) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.28f))
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size * 0.55f)) {
            val w = this.size.width
            val h = this.size.height
            val strokeW = w * 0.12f

            // Spine
            drawLine(
                color = Color.White,
                start = androidx.compose.ui.geometry.Offset(w * 0.22f, h * 0.1f),
                end = androidx.compose.ui.geometry.Offset(w * 0.22f, h * 0.9f),
                strokeWidth = strokeW,
                cap = androidx.compose.ui.graphics.StrokeCap.Round
            )
            // Top Curve
            val path1 = Path().apply {
                moveTo(w * 0.22f, h * 0.22f)
                cubicTo(w * 0.5f, h * 0.05f, w * 0.8f, h * 0.15f, w * 0.9f, h * 0.35f)
            }
            drawPath(path1, Color.White, style = Stroke(width = strokeW, cap = androidx.compose.ui.graphics.StrokeCap.Round))

            // Bottom Curve
            val path2 = Path().apply {
                moveTo(w * 0.22f, h * 0.78f)
                cubicTo(w * 0.5f, h * 0.95f, w * 0.8f, h * 0.85f, w * 0.9f, h * 0.65f)
            }
            drawPath(path2, Color.White, style = Stroke(width = strokeW, cap = androidx.compose.ui.graphics.StrokeCap.Round))
        }
    }
}

// -------------------------------------------------------------
// Screen 1: Splash Screen
// -------------------------------------------------------------
@Composable
fun SplashScreen(onStartClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0F1420),
                        Color(0xFF1E2638),
                        Color(0xFF2A3650)
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.height(40.dp))

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                BiblioLogo(size = 90.dp)
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = "B I B L I O",
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 36.sp,
                    color = Color.White,
                    letterSpacing = 6.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Katalog & Pencarian Buku Publik",
                    fontSize = 14.sp,
                    color = Color.White.copy(alpha = 0.7f),
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(16.dp))
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.White.copy(alpha = 0.1f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
                ) {
                    Text(
                        text = "Powered by Open Library API",
                        fontSize = 11.sp,
                        color = Color.White.copy(alpha = 0.8f),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Button(
                    onClick = onStartClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(28.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White)
                ) {
                    Text(
                        text = "Mulai Jelajahi Buku",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F1420)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        Icons.Default.ArrowForward,
                        contentDescription = null,
                        tint = Color(0xFF0F1420),
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    text = "Aplikasi Bebas Digunakan • Data Publik",
                    fontSize = 11.sp,
                    color = Color.White.copy(alpha = 0.4f)
                )
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}

// -------------------------------------------------------------
// Screen 2: Catalog Screen
// -------------------------------------------------------------
@Composable
fun BiblioCatalogScreen(
    searchQuery: String,
    onQueryChange: (String) -> Unit,
    selectedCategory: String,
    onCategorySelect: (String) -> Unit,
    books: List<Book>,
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onSearchSubmit: () -> Unit = {},
    onBookClick: (Book) -> Unit,
    onGuideClick: () -> Unit,
    activeTab: String,
    onTabSelect: (String) -> Unit
) {
    val categories = remember { listOf("Semua", "Fiksi", "Sains", "Sastra", "Sejarah", "Teknologi") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF131826),
                        Color(0xFF222B42),
                        Color(0xFFE8EEF5),
                        Color(0xFFF2F5FA)
                    ),
                    startY = 0f,
                    endY = 1600f
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
                .padding(top = 44.dp)
        ) {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BiblioLogo(size = 42.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "B I B L I O",
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = Color.White,
                            letterSpacing = 2.sp
                        )
                        Text(
                            text = "Open Library",
                            fontSize = 11.sp,
                            color = Color.White.copy(alpha = 0.6f)
                        )
                    }
                }

                Surface(
                    onClick = onGuideClick,
                    shape = RoundedCornerShape(20.dp),
                    color = Color.White.copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Info,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Panduan", fontSize = 12.sp, color = Color.White)
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Glassmorphic Search Bar
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                color = Color.White.copy(alpha = 0.18f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Search,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.7f),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onQueryChange,
                        placeholder = { Text("Cari judul buku atau penulis...", color = Color.White.copy(alpha = 0.5f), fontSize = 13.sp) },
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedBorderColor = Color.Transparent,
                            focusedBorderColor = Color.Transparent,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = onSearchSubmit,
                        shape = RoundedCornerShape(20.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        Text("Cari", color = Color(0xFF0F1420), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Horizontal Category Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEach { category ->
                    val isSelected = category == selectedCategory
                    Surface(
                        onClick = { onCategorySelect(category) },
                        shape = RoundedCornerShape(20.dp),
                        color = if (isSelected) Color.White.copy(alpha = 0.3f) else Color.White.copy(alpha = 0.1f),
                        border = BorderStroke(1.dp, if (isSelected) Color.White else Color.White.copy(alpha = 0.2f))
                    ) {
                        Text(
                            text = category,
                            fontSize = 12.sp,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Dynamic Status Pill
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.White.copy(alpha = 0.25f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = "${books.size} buku ditemukan${if (searchQuery.isNotBlank()) " untuk \"$searchQuery\"" else ""}",
                        fontSize = 11.sp,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = Color.White)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Memuat data dari Open Library API...", color = Color.White, fontSize = 12.sp)
                    }
                }
            } else if (errorMessage != null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White.copy(alpha = 0.9f)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = Color(0xFFEF4444), modifier = Modifier.size(32.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(errorMessage, fontSize = 13.sp, color = Color(0xFF0F172A), textAlign = TextAlign.Center)
                    }
                }
            } else {
                // Book Cards List
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(bottom = 90.dp)
                ) {
                    items(books) { book ->
                        BiblioBookCard(book = book, onDetailClick = { onBookClick(book) })
                    }
                }
            }
        }

        // Floating Glassmorphic Bottom Navigation Bar
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 20.dp, start = 20.dp, end = 20.dp)
        ) {
            FloatingBottomNav(
                activeTab = activeTab,
                onTabSelect = onTabSelect
            )
        }
    }
}

// Book Card Composable
@Composable
fun BiblioBookCard(book: Book, onDetailClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onDetailClick() },
        shape = RoundedCornerShape(20.dp),
        color = Color.White.copy(alpha = 0.95f),
        border = BorderStroke(1.dp, Color.White),
        shadowElevation = 4.dp
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = book.coverUrl,
                contentDescription = book.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(64.dp, 92.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFFCBD5E1))
            )

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = book.title,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = Color(0xFF0F172A)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Oleh ${book.author}",
                    fontSize = 12.sp,
                    color = Color(0xFF64748B)
                )
                Spacer(modifier = Modifier.height(6.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFFEF3C7)
                    ) {
                        Text(
                            text = book.year,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF92400E),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFE0F2FE)
                    ) {
                        Text(
                            text = book.editions,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF075985),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            IconButton(onClick = onDetailClick) {
                Icon(
                    Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = Color(0xFF64748B)
                )
            }
        }
    }
}

// -------------------------------------------------------------
// Screen 3: Detail Buku Screen
// -------------------------------------------------------------
@Composable
fun BiblioDetailScreen(book: Book, onBackClick: () -> Unit) {
    val context = LocalContext.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF131826),
                        Color(0xFF242F4A),
                        Color(0xFFEEF2F7),
                        Color(0xFFF6F8FC)
                    ),
                    startY = 0f,
                    endY = 1200f
                )
            )
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
                .padding(top = 44.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            item {
                // Top Navigation Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = onBackClick,
                        shape = RoundedCornerShape(20.dp),
                        color = Color.White.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.ChevronLeft, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(2.dp))
                            Text("Kembali", fontSize = 12.sp, color = Color.White)
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BiblioLogo(size = 32.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "B I B L I O",
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = Color.White,
                            letterSpacing = 2.sp
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            onClick = { },
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Outlined.BookmarkBorder, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                        }
                        Surface(
                            onClick = { },
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Outlined.Share, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            item {
                // Large Floating Book Cover
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = book.coverUrl,
                        contentDescription = book.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(160.dp, 230.dp)
                            .shadow(16.dp, RoundedCornerShape(12.dp))
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFCBD5E1))
                    )
                }
            }

            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = book.title,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp,
                        color = Color(0xFF0F172A),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Oleh ${book.author}",
                        fontSize = 14.sp,
                        color = Color(0xFF475569)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.White.copy(alpha = 0.8f),
                        border = BorderStroke(1.dp, Color(0xFFCBD5E1))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Language, contentDescription = null, tint = Color(0xFF475569), modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Sumber: Open Library API (Data Publik)", fontSize = 11.sp, color = Color(0xFF475569))
                        }
                    }
                }
            }

            item {
                // Attribute Pills Wrap
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BadgePill("Tahun Terbit • ${book.year}", Color(0xFFFEF3C7), Color(0xFF92400E))
                        BadgePill(book.editions, Color(0xFFE0F2FE), Color(0xFF075985))
                        BadgePill("ISBN • ${book.isbn}", Color(0xFFF3E8FF), Color(0xFF6B21A8))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BadgePill("Bahasa • ${book.language}", Color(0xFFE0E7FF), Color(0xFF3730A3))
                        BadgePill("Format • ${book.format}", Color(0xFFCCFBF1), Color(0xFF115E59))
                    }
                }
            }

            item {
                // Synopsis Card
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.MenuBook, contentDescription = null, tint = Color(0xFF0F172A), modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Sinopsis Buku", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color(0xFF0F172A))
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = book.synopsis,
                            fontSize = 13.sp,
                            color = Color(0xFF334155),
                            lineHeight = 20.sp
                        )
                    }
                }
            }

            item {
                // Action Buttons
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            val url = if (book.isbn.startsWith("OL")) {
                                "https://openlibrary.org/works/${book.isbn}"
                            } else if (book.isbn.length >= 10 && book.isbn.all { it.isDigit() || it == 'X' || it == 'x' }) {
                                "https://openlibrary.org/isbn/${book.isbn}"
                            } else {
                                "https://openlibrary.org/search?q=${Uri.encode(book.title)}"
                            }
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                            context.startActivity(intent)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(Color(0xFF3B82F6), Color(0xFF6366F1))
                                    ),
                                    shape = RoundedCornerShape(16.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("Buka di Web Open Library", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(Icons.Default.NorthEast, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                }
                                Text("(Membuka browser untuk detail lebih lanjut)", fontSize = 10.sp, color = Color.White.copy(alpha = 0.8f))
                            }
                        }
                    }

                    Surface(
                        onClick = onBackClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, Color(0xFFCBD5E1))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.ChevronLeft, contentDescription = null, tint = Color(0xFF0F172A), modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Kembali ke Daftar Buku", color = Color(0xFF0F172A), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BadgePill(text: String, bgColor: Color, textColor: Color) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bgColor
    ) {
        Text(
            text = text,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = textColor,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

// -------------------------------------------------------------
// Screen 4: Scan Guide & History Screen
// -------------------------------------------------------------
@Composable
fun BiblioGuideHistoryScreen(
    historyItems: List<ScanHistoryItem>,
    isCameraActive: Boolean = false,
    onCloseCamera: () -> Unit = {},
    onBarcodeScanned: (String) -> Unit = {},
    onBackClick: () -> Unit,
    onBookDetailClick: (Book) -> Unit,
    onClearAll: () -> Unit,
    activeTab: String,
    onTabSelect: (String) -> Unit,
    onRequestCameraPermission: () -> Unit = {}
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF131826),
                        Color(0xFF222B42),
                        Color(0xFFE8EEF5),
                        Color(0xFFF2F5FA)
                    ),
                    startY = 0f,
                    endY = 1200f
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
                .padding(top = 44.dp)
        ) {
            // Top Navigation Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onBackClick,
                    shape = RoundedCornerShape(20.dp),
                    color = Color.White.copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.ChevronLeft, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(2.dp))
                        Text("Kembali", fontSize = 12.sp, color = Color.White)
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    BiblioLogo(size = 32.dp)
                    Spacer(modifier = Modifier.width(6.dp))
                    Column {
                        Text(
                            text = "B I B L I O",
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = Color.White,
                            letterSpacing = 2.sp
                        )
                        Text("Scan Guide & History", fontSize = 10.sp, color = Color.White.copy(alpha = 0.6f))
                    }
                }

                Surface(
                    onClick = { },
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.AccountCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(bottom = 90.dp)
            ) {
                item {
                    Text(
                        text = "Panduan & Riwayat Scan",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A)
                    )
                }

                if (isCameraActive) {
                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(280.dp),
                            shape = RoundedCornerShape(20.dp),
                            color = Color.Black,
                            border = BorderStroke(2.dp, Color(0xFF4F46E5))
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                CameraScannerView(
                                    onBarcodeDetected = onBarcodeScanned
                                )
                                Surface(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(8.dp),
                                    shape = CircleShape,
                                    color = Color.Black.copy(alpha = 0.6f),
                                    onClick = onCloseCamera
                                ) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "Tutup Kamera",
                                        tint = Color.White,
                                        modifier = Modifier.padding(6.dp).size(20.dp)
                                    )
                                }
                                Text(
                                    text = "Arahkan kamera ke barcode ISBN...",
                                    fontSize = 11.sp,
                                    color = Color.White,
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .background(Color.Black.copy(alpha = 0.7f))
                                        .padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                item {
                    // Card 1: PANDUAN SCAN BARCODE
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = Color.White.copy(alpha = 0.95f),
                        border = BorderStroke(1.dp, Color.White)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "1. PANDUAN SCAN BARCODE (ISBN)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = Color(0xFF0F172A)
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            StepperItem(
                                number = "1",
                                title = "1. Cari Barcode",
                                desc = "Temukan kode batang ISBN 10/13 di sampul belakang buku.",
                                icon = Icons.Default.QrCodeScanner
                            )
                            StepperItem(
                                number = "2",
                                title = "2. Sejajarkan Kamera",
                                desc = "Posisikan garis panduan tepat di atas kode batang.",
                                icon = Icons.Default.CameraAlt
                            )
                            StepperItem(
                                number = "3",
                                title = "3. Fokus & Stabil",
                                desc = "Jaga jarak ±15 cm di tempat terang, hindari bayangan.",
                                icon = Icons.Default.CenterFocusWeak
                            )
                            StepperItem(
                                number = "4",
                                title = "4. Lihat Hasil",
                                desc = "Data buku otomatis terambil dari Open Library API.",
                                icon = Icons.Default.MenuBook,
                                isLast = true
                            )
                        }
                    }
                }

                item {
                    // Card 2: RIWAYAT SCAN TERAKHIR
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = Color.White.copy(alpha = 0.95f),
                        border = BorderStroke(1.dp, Color.White)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "2. RIWAYAT SCAN TERAKHIR",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = Color(0xFF0F172A)
                                    )
                                }

                                Surface(
                                    onClick = onClearAll,
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFFF1F5F9)
                                ) {
                                    Text(
                                        text = "Hapus Semua",
                                        fontSize = 11.sp,
                                        color = Color(0xFF64748B),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Riwayat Tersimpan", fontSize = 12.sp, color = Color(0xFF64748B))
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(shape = RoundedCornerShape(10.dp), color = Color(0xFFE2E8F0)) {
                                    Text("${historyItems.size} Buku", fontSize = 11.sp, color = Color(0xFF334155), modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            if (historyItems.isEmpty()) {
                                Text("Belum ada riwayat scan.", fontSize = 12.sp, color = Color(0xFF94A3B8), modifier = Modifier.padding(vertical = 8.dp))
                            } else {
                                historyItems.forEach { item ->
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp),
                                        shape = RoundedCornerShape(14.dp),
                                        color = Color(0xFFF8FAFC),
                                        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            AsyncImage(
                                                model = item.book.coverUrl,
                                                contentDescription = null,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(44.dp, 60.dp)
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(Color(0xFFCBD5E1))
                                            )

                                            Spacer(modifier = Modifier.width(10.dp))

                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(item.book.title, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF0F172A))
                                                Text("Oleh ${item.book.author}", fontSize = 11.sp, color = Color(0xFF64748B))
                                                Text("ISBN: ${item.isbn}", fontSize = 10.sp, color = Color(0xFF64748B))
                                                Text(item.timeAgo, fontSize = 10.sp, color = Color(0xFF94A3B8))
                                            }

                                            OutlinedButton(
                                                onClick = { onBookDetailClick(item.book) },
                                                shape = RoundedCornerShape(12.dp),
                                                border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                                modifier = Modifier.height(28.dp)
                                            ) {
                                                Text("Buka Detail ->", fontSize = 10.sp, color = Color(0xFF0F172A))
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            Button(
                                onClick = onRequestCameraPermission,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = RoundedCornerShape(24.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4F46E5))
                            ) {
                                Icon(Icons.Default.QrCodeScanner, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Mulai Scan ISBN Baru", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.White)
                            }
                        }
                    }
                }
            }
        }

        // Floating Bottom Navigation Bar
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 20.dp, start = 20.dp, end = 20.dp)
        ) {
            FloatingBottomNav(
                activeTab = activeTab,
                onTabSelect = onTabSelect
            )
        }
    }
}

@Composable
fun StepperItem(
    number: String,
    title: String,
    desc: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isLast: Boolean = false
) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFE0E7FF)),
                contentAlignment = Alignment.Center
            ) {
                Text(number, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFF3730A3))
            }
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(36.dp)
                        .background(Color(0xFFCBD5E1))
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF0F172A))
            Text(desc, fontSize = 11.sp, color = Color(0xFF64748B))
        }

        Icon(icon, contentDescription = null, tint = Color(0xFF64748B), modifier = Modifier.size(20.dp))
    }
}

// -------------------------------------------------------------
// Glassmorphic Floating Bottom Navigation
// -------------------------------------------------------------
@Composable
fun FloatingBottomNav(
    activeTab: String,
    onTabSelect: (String) -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .shadow(12.dp, RoundedCornerShape(32.dp)),
        shape = RoundedCornerShape(32.dp),
        color = Color.White.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, Color.White)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NavItem(
                icon = Icons.Default.Search,
                label = "Cari Buku",
                isSelected = activeTab == "Cari Buku",
                onClick = { onTabSelect("Cari Buku") }
            )
            NavItem(
                icon = Icons.Default.QrCodeScanner,
                label = "Scan ISBN",
                isSelected = activeTab == "Scan ISBN",
                onClick = { onTabSelect("Scan ISBN") }
            )
            NavItem(
                icon = Icons.Default.MenuBook,
                label = "Panduan & Riwayat",
                isSelected = activeTab == "Panduan & Riwayat" || activeTab == "Scan & Panduan",
                onClick = { onTabSelect("Panduan & Riwayat") }
            )
        }
    }
}

@Composable
fun NavItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    if (isSelected) {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFFEEF2FF)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(icon, contentDescription = label, tint = Color(0xFF4F46E5), modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF4F46E5))
            }
        }
    } else {
        IconButton(onClick = onClick) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(icon, contentDescription = label, tint = Color(0xFF64748B), modifier = Modifier.size(20.dp))
                Text(label, fontSize = 10.sp, color = Color(0xFF64748B))
            }
        }
    }
}

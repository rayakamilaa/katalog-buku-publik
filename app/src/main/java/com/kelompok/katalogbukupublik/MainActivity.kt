package com.kelompok.katalogbukupublik

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import coil.compose.AsyncImage
import com.kelompok.katalogbukupublik.data.repository.BookRepository
import kotlinx.coroutines.launch

// =============================================================
// MODEL UNTUK TAMPILAN BIBLIO
// =============================================================

data class Book(
    val id: Int,
    val title: String,
    val author: String,
    val year: String,
    val editions: String,
    val isbn: String,
    val coverUrl: String,
    val language: String = "Tidak tersedia",
    val format: String = "Tidak tersedia",
    val synopsis: String = "Informasi sinopsis belum tersedia.",
    val openLibraryUrl: String = "https://openlibrary.org",
    val apiBook: com.kelompok.katalogbukupublik.data.model.Book? = null
)

data class ScanHistoryItem(
    val book: Book,
    val timeAgo: String,
    val isbn: String
)

sealed class Screen {
    object Splash : Screen()
    object Catalog : Screen()
    data class Detail(val book: Book) : Screen()
    object GuideHistory : Screen()
    object Scanner : Screen()
}

// =============================================================
// MAIN ACTIVITY
// =============================================================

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

// =============================================================
// MAIN APP + INTEGRASI OPEN LIBRARY API
// =============================================================

@Composable
fun BiblioApp() {
    var currentScreen by remember {
        mutableStateOf<Screen>(Screen.Splash)
    }

    var searchQuery by remember {
        mutableStateOf("Laskar Pelangi")
    }

    var selectedCategory by remember {
        mutableStateOf("Semua")
    }

    val repository = remember {
        BookRepository()
    }

    val scope = rememberCoroutineScope()

    var apiBooks by remember {
        mutableStateOf<List<Book>>(emptyList())
    }

    var isLoading by remember {
        mutableStateOf(false)
    }

    var searchStatus by remember {
        mutableStateOf(
            "Masukkan judul atau nama penulis, lalu tekan Cari."
        )
    }

    var scanHistory by remember {
        mutableStateOf<List<ScanHistoryItem>>(emptyList())
    }

    // KONVERSI DATA OPEN LIBRARY KE MODEL BIBLIO
    fun convertApiBooks(
        result: List<com.kelompok.katalogbukupublik.data.model.Book>
    ): List<Book> {
        return result.mapIndexed { index, apiBook ->

            val openLibraryKey =
                apiBook.key?.removePrefix("/") ?: ""

            Book(
                id = index + 1,
                title = apiBook.title ?: "Tanpa Judul",
                author = apiBook.authors?.joinToString(", ")
                    ?: "Penulis tidak diketahui",
                year = apiBook.firstPublishYear?.toString()
                    ?: "Tidak diketahui",
                editions = "${apiBook.editionCount ?: 0} Edisi",
                isbn = apiBook.isbns?.firstOrNull()
                    ?: "Tidak tersedia",
                coverUrl = apiBook.coverUrl ?: "",
                language = apiBook.languages?.joinToString(", ")
                    ?: "Tidak tersedia",
                format = apiBook.physicalFormats?.firstOrNull()
                    ?: "Tidak tersedia",
                synopsis = "Informasi sinopsis belum tersedia.",
                openLibraryUrl = if (openLibraryKey.isNotBlank()) {
                    "https://openlibrary.org/$openLibraryKey"
                } else {
                    "https://openlibrary.org"
                },
                apiBook = apiBook
            )
        }
    }

    // MEMBUKA DETAIL DAN MENGAMBIL DATA LENGKAP DARI API
    fun openBookDetail(book: Book) {
        currentScreen = Screen.Detail(book)

        val sourceBook = book.apiBook ?: return

        scope.launch {
            searchStatus = "Sedang mengambil detail buku..."

            repository.getBookDetail(sourceBook).fold(
                onSuccess = { detail ->

                    val updatedBook = book.copy(
                        title = detail.title,
                        author = detail.authorsFormatted,
                        year = detail.firstPublishYear?.toString()
                            ?: book.year,
                        editions = if (detail.editionCount > 0) {
                            "${detail.editionCount} Edisi"
                        } else {
                            book.editions
                        },
                        coverUrl = detail.coverUrl ?: book.coverUrl,
                        language = detail.language,
                        format = detail.publishFormat,
                        synopsis = detail.description,
                        openLibraryUrl = detail.openLibraryUrl
                    )

                    val activeScreen = currentScreen

                    if (
                        activeScreen is Screen.Detail &&
                        activeScreen.book.id == book.id &&
                        activeScreen.book.title == book.title
                    ) {
                        currentScreen = Screen.Detail(updatedBook)
                    }
                },

                onFailure = { error ->
                    searchStatus =
                        "Detail buku gagal dimuat: ${
                            error.localizedMessage ?: "Coba lagi."
                        }"
                }
            )
        }
    }

    // PENCARIAN BUKU BERDASARKAN JUDUL ATAU PENULIS
    fun searchBooks() {
        if (searchQuery.isBlank()) {
            searchStatus = "Masukkan judul buku atau nama penulis."
            apiBooks = emptyList()
            return
        }

        scope.launch {
            isLoading = true
            searchStatus = "Sedang mencari buku..."
            apiBooks = emptyList()

            try {
                repository.searchBooks(searchQuery.trim()).fold(
                    onSuccess = { result ->

                        apiBooks = convertApiBooks(result)

                        searchStatus = if (apiBooks.isEmpty()) {
                            "Buku tidak ditemukan untuk \"$searchQuery\"."
                        } else {
                            "${apiBooks.size} buku ditemukan untuk \"$searchQuery\"."
                        }
                    },

                    onFailure = { error ->
                        searchStatus =
                            "Pencarian gagal: ${
                                error.localizedMessage
                                    ?: "Periksa koneksi internet."
                            }"
                    }
                )
            } catch (e: Exception) {
                searchStatus =
                    "Terjadi kesalahan: ${
                        e.localizedMessage ?: "Silakan coba lagi."
                    }"
            } finally {
                isLoading = false
            }
        }
    }

    // PENCARIAN BUKU SETELAH ISBN BERHASIL DISCAN
    fun searchBooksByScannedIsbn(isbn: String) {
        searchQuery = isbn
        currentScreen = Screen.Catalog

        scope.launch {
            isLoading = true
            searchStatus = "ISBN $isbn terbaca. Sedang mencari buku..."
            apiBooks = emptyList()

            try {
                repository.searchBooksByIsbn(isbn).fold(
                    onSuccess = { result ->

                        apiBooks = convertApiBooks(result).map {
                            it.copy(isbn = isbn)
                        }

                        searchStatus = if (apiBooks.isEmpty()) {
                            "Buku dengan ISBN $isbn tidak ditemukan."
                        } else {
                            "${apiBooks.size} hasil buku ditemukan untuk ISBN $isbn."
                        }

                        scanHistory = scanHistory + ScanHistoryItem(
                            book = apiBooks.firstOrNull() ?: Book(
                                id = 0,
                                title = "Buku tidak ditemukan",
                                author = "Tidak diketahui",
                                year = "-",
                                editions = "-",
                                isbn = isbn,
                                coverUrl = ""
                            ),
                            timeAgo = "Baru saja",
                            isbn = isbn
                        )
                    },

                    onFailure = { error ->
                        searchStatus =
                            "Pencarian ISBN gagal: ${
                                error.localizedMessage
                                    ?: "Periksa koneksi internet."
                            }"
                    }
                )
            } catch (e: Exception) {
                searchStatus =
                    "Terjadi kesalahan: ${
                        e.localizedMessage ?: "Silakan coba lagi."
                    }"
            } finally {
                isLoading = false
            }
        }
    }

    // NAVIGASI APLIKASI
    Box(modifier = Modifier.fillMaxSize()) {

        when (val screen = currentScreen) {

            is Screen.Splash -> {
                SplashScreen(
                    onStartClick = {
                        currentScreen = Screen.Catalog
                    }
                )
            }

            is Screen.Catalog -> {
                BiblioCatalogScreen(
                    searchQuery = searchQuery,
                    onQueryChange = {
                        searchQuery = it
                    },
                    selectedCategory = selectedCategory,
                    onCategorySelect = {
                        selectedCategory = it
                    },
                    books = apiBooks,
                    searchStatus = searchStatus,
                    isLoading = isLoading,
                    onSearchClick = {
                        searchBooks()
                    },
                    onBookClick = { book ->
                        openBookDetail(book)
                    },
                    onGuideClick = {
                        currentScreen = Screen.GuideHistory
                    },
                    activeTab = "Cari Buku",
                    onTabSelect = { tab ->
                        when (tab) {
                            "Panduan & Riwayat" -> {
                                currentScreen = Screen.GuideHistory
                            }

                            "Scan ISBN" -> {
                                currentScreen = Screen.Scanner
                            }
                        }
                    }
                )
            }

            is Screen.Detail -> {
                BiblioDetailScreen(
                    book = screen.book,
                    onBackClick = {
                        currentScreen = Screen.Catalog
                    }
                )
            }

            is Screen.GuideHistory -> {
                BiblioGuideHistoryScreen(
                    historyItems = scanHistory,
                    onBackClick = {
                        currentScreen = Screen.Catalog
                    },
                    onBookDetailClick = { book ->
                        openBookDetail(book)
                    },
                    onClearAll = {
                        scanHistory = emptyList()
                    },
                    activeTab = "Scan & Panduan",
                    onTabSelect = { tab ->
                        when (tab) {
                            "Cari Buku" -> {
                                currentScreen = Screen.Catalog
                            }

                            "Scan ISBN" -> {
                                currentScreen = Screen.Scanner
                            }
                        }
                    }
                )
            }

            is Screen.Scanner -> {
                IsbnScannerScreen(
                    onIsbnDetected = { isbn ->
                        searchBooksByScannedIsbn(isbn)
                    },
                    onClose = {
                        currentScreen = Screen.Catalog
                    }
                )
            }
        }
    }
}

// =============================================================
// LOGO BIBLIO
// =============================================================

@Composable
fun BiblioLogo(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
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

            drawLine(
                color = Color.White,
                start = androidx.compose.ui.geometry.Offset(w * 0.22f, h * 0.1f),
                end = androidx.compose.ui.geometry.Offset(w * 0.22f, h * 0.9f),
                strokeWidth = strokeW
            )

            val path1 = Path().apply {
                moveTo(w * 0.22f, h * 0.15f)
                cubicTo(
                    w * 0.85f, h * 0.15f,
                    w * 0.85f, h * 0.48f,
                    w * 0.22f, h * 0.48f
                )
            }

            drawPath(
                path = path1,
                color = Color.White,
                style = Stroke(width = strokeW)
            )

            val path2 = Path().apply {
                moveTo(w * 0.22f, h * 0.48f)
                cubicTo(
                    w * 0.92f, h * 0.48f,
                    w * 0.92f, h * 0.85f,
                    w * 0.22f, h * 0.85f
                )
            }

            drawPath(
                path = path2,
                color = Color.White,
                style = Stroke(width = strokeW)
            )

            val path3 = Path().apply {
                moveTo(w * 0.38f, h * 0.3f)
                cubicTo(
                    w * 0.65f, h * 0.3f,
                    w * 0.65f, h * 0.45f,
                    w * 0.38f, h * 0.45f
                )
            }

            drawPath(
                path = path3,
                color = Color.White.copy(alpha = 0.8f),
                style = Stroke(width = strokeW * 0.7f)
            )

            val path4 = Path().apply {
                moveTo(w * 0.38f, h * 0.55f)
                cubicTo(
                    w * 0.7f, h * 0.55f,
                    w * 0.7f, h * 0.72f,
                    w * 0.38f, h * 0.72f
                )
            }

            drawPath(
                path = path4,
                color = Color.White.copy(alpha = 0.8f),
                style = Stroke(width = strokeW * 0.7f)
            )
        }
    }
}

// =============================================================
// SPLASH SCREEN
// =============================================================

@Composable
fun SplashScreen(onStartClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF0F1420),
                        Color(0xFF1B2438),
                        Color(0xFF121726)
                    )
                )
            )
            .clickable { onStartClick() },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            BiblioLogo(size = 110.dp)

            Spacer(modifier = Modifier.height(32.dp))

            Text(
                text = "B I B L I O",
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = 34.sp,
                color = Color.White,
                letterSpacing = 6.sp
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Discover Books, Find Your Story.",
                fontSize = 14.sp,
                color = Color.White.copy(alpha = 0.7f)
            )
        }

        Text(
            text = "Open Library Catalog Companion",
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 32.dp),
            fontSize = 12.sp,
            color = Color.White.copy(alpha = 0.4f)
        )
    }
}

// =============================================================
// CATALOG SCREEN
// =============================================================

@Composable
fun BiblioCatalogScreen(
    searchQuery: String,
    onQueryChange: (String) -> Unit,
    selectedCategory: String,
    onCategorySelect: (String) -> Unit,
    books: List<Book>,
    searchStatus: String,
    isLoading: Boolean,
    onSearchClick: () -> Unit,
    onBookClick: (Book) -> Unit,
    onGuideClick: () -> Unit,
    activeTab: String,
    onTabSelect: (String) -> Unit
) {
    val categories = listOf(
        "Semua", "Fiksi", "Sains", "Sastra", "Sejarah", "Teknologi"
    )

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
                            "B I B L I O",
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = Color.White,
                            letterSpacing = 2.sp
                        )

                        Text(
                            "Open Library",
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
                        modifier = Modifier.padding(
                            horizontal = 12.dp,
                            vertical = 6.dp
                        ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Info,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )

                        Spacer(modifier = Modifier.width(4.dp))

                        Text(
                            "Panduan",
                            fontSize = 12.sp,
                            color = Color.White
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // SEARCH BAR
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                color = Color.White.copy(alpha = 0.18f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f))
            ) {
                Row(
                    modifier = Modifier.padding(
                        horizontal = 14.dp,
                        vertical = 6.dp
                    ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Search,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.7f)
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onQueryChange,
                        placeholder = {
                            Text(
                                "Cari judul buku atau penulis...",
                                color = Color.White.copy(alpha = 0.5f),
                                fontSize = 13.sp
                            )
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedBorderColor = Color.Transparent,
                            focusedBorderColor = Color.Transparent,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            cursorColor = Color.White
                        ),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )

                    Button(
                        onClick = onSearchClick,
                        enabled = !isLoading,
                        shape = RoundedCornerShape(20.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            disabledContainerColor = Color.LightGray
                        ),
                        contentPadding = PaddingValues(
                            horizontal = 16.dp,
                            vertical = 6.dp
                        )
                    ) {
                        Text(
                            if (isLoading) "..." else "Cari",
                            color = Color(0xFF0F1420),
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // CATEGORY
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
                        color = if (isSelected) {
                            Color.White.copy(alpha = 0.3f)
                        } else {
                            Color.White.copy(alpha = 0.1f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) Color.White
                            else Color.White.copy(alpha = 0.2f)
                        )
                    ) {
                        Text(
                            text = category,
                            fontSize = 12.sp,
                            color = Color.White,
                            modifier = Modifier.padding(
                                horizontal = 14.dp,
                                vertical = 6.dp
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // STATUS PENCARIAN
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
                        text = searchStatus,
                        fontSize = 11.sp,
                        color = Color.White,
                        modifier = Modifier.padding(
                            horizontal = 16.dp,
                            vertical = 6.dp
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // BOOK LIST
            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = Color.White)
                }
            } else if (books.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Belum ada buku ditampilkan.\nSilakan lakukan pencarian.",
                        color = Color(0xFF475569),
                        textAlign = TextAlign.Center,
                        fontSize = 13.sp
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(bottom = 90.dp)
                ) {
                    items(books) { book ->
                        BiblioBookCard(
                            book = book,
                            onDetailClick = {
                                onBookClick(book)
                            }
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(
                    bottom = 20.dp,
                    start = 20.dp,
                    end = 20.dp
                )
        ) {
            FloatingBottomNav(
                activeTab = activeTab,
                onTabSelect = onTabSelect
            )
        }
    }
}

// =============================================================
// BOOK CARD
// =============================================================

@Composable
fun BiblioBookCard(
    book: Book,
    onDetailClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(4.dp, RoundedCornerShape(20.dp))
            .clickable { onDetailClick() },
        shape = RoundedCornerShape(20.dp),
        color = Color.White.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, Color.White)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = book.coverUrl.ifBlank { null },
                contentDescription = book.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(70.dp, 100.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFFCBD5E1))
            )

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = book.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = Color(0xFF0F172A)
                )

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = book.author,
                    fontSize = 13.sp,
                    color = Color(0xFF64748B)
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFF1F5F9)
                    ) {
                        Text(
                            "Tahun: ${book.year}",
                            fontSize = 11.sp,
                            color = Color(0xFF475569),
                            modifier = Modifier.padding(
                                horizontal = 8.dp,
                                vertical = 3.dp
                            )
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFF1F5F9)
                    ) {
                        Text(
                            book.editions,
                            fontSize = 11.sp,
                            color = Color(0xFF475569),
                            modifier = Modifier.padding(
                                horizontal = 8.dp,
                                vertical = 3.dp
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedButton(
                    onClick = onDetailClick,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                    contentPadding = PaddingValues(
                        horizontal = 12.dp,
                        vertical = 4.dp
                    ),
                    modifier = Modifier.height(30.dp)
                ) {
                    Text(
                        "Lihat Detail →",
                        fontSize = 11.sp,
                        color = Color(0xFF0F172A)
                    )
                }
            }
        }
    }
}

// =============================================================
// DETAIL SCREEN
// =============================================================

@Composable
fun BiblioDetailScreen(
    book: Book,
    onBackClick: () -> Unit
) {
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
                            modifier = Modifier.padding(
                                horizontal = 12.dp,
                                vertical = 6.dp
                            ),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.ChevronLeft,
                                contentDescription = null,
                                tint = Color.White
                            )

                            Text(
                                "Kembali",
                                fontSize = 12.sp,
                                color = Color.White
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BiblioLogo(size = 32.dp)

                        Spacer(modifier = Modifier.width(6.dp))

                        Text(
                            "B I B L I O",
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = Color.White,
                            letterSpacing = 2.sp
                        )
                    }
                }
            }

            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = book.coverUrl.ifBlank { null },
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
                            modifier = Modifier.padding(
                                horizontal = 12.dp,
                                vertical = 4.dp
                            ),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Language,
                                contentDescription = null,
                                tint = Color(0xFF475569),
                                modifier = Modifier.size(14.dp)
                            )

                            Spacer(modifier = Modifier.width(4.dp))

                            Text(
                                "Sumber: Open Library API",
                                fontSize = 11.sp,
                                color = Color(0xFF475569)
                            )
                        }
                    }
                }
            }

            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BadgePill(
                            "Tahun • ${book.year}",
                            Color(0xFFFEF3C7),
                            Color(0xFF92400E)
                        )

                        BadgePill(
                            book.editions,
                            Color(0xFFE0F2FE),
                            Color(0xFF075985)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BadgePill(
                            "ISBN • ${book.isbn}",
                            Color(0xFFF3E8FF),
                            Color(0xFF6B21A8)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BadgePill(
                            "Bahasa • ${book.language}",
                            Color(0xFFE0E7FF),
                            Color(0xFF3730A3)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BadgePill(
                            "Format • ${book.format}",
                            Color(0xFFCCFBF1),
                            Color(0xFF115E59)
                        )
                    }
                }
            }

            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.MenuBook,
                                contentDescription = null,
                                tint = Color(0xFF0F172A),
                                modifier = Modifier.size(18.dp)
                            )

                            Spacer(modifier = Modifier.width(6.dp))

                            Text(
                                "Sinopsis Buku",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = Color(0xFF0F172A)
                            )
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
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {

                    Button(
                        onClick = {
                            val intent = Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse(book.openLibraryUrl)
                            )
                            context.startActivity(intent)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF4F46E5)
                        )
                    ) {
                        Text(
                            "Buka di Web Open Library",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )

                        Spacer(modifier = Modifier.width(4.dp))

                        Icon(
                            Icons.Default.NorthEast,
                            contentDescription = null,
                            tint = Color.White
                        )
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
                            Text(
                                "Kembali ke Daftar Buku",
                                color = Color(0xFF0F172A),
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

// =============================================================
// BADGE DETAIL
// =============================================================

@Composable
fun BadgePill(
    text: String,
    bgColor: Color,
    textColor: Color
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bgColor
    ) {
        Text(
            text = text,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = textColor,
            modifier = Modifier.padding(
                horizontal = 10.dp,
                vertical = 4.dp
            )
        )
    }
}

// =============================================================
// GUIDE & HISTORY SCREEN
// =============================================================

@Composable
fun BiblioGuideHistoryScreen(
    historyItems: List<ScanHistoryItem>,
    onBackClick: () -> Unit,
    onBookDetailClick: (Book) -> Unit,
    onClearAll: () -> Unit,
    activeTab: String,
    onTabSelect: (String) -> Unit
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
                        modifier = Modifier.padding(
                            horizontal = 12.dp,
                            vertical = 6.dp
                        ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.ChevronLeft,
                            contentDescription = null,
                            tint = Color.White
                        )

                        Text(
                            "Kembali",
                            fontSize = 12.sp,
                            color = Color.White
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    BiblioLogo(size = 32.dp)

                    Spacer(modifier = Modifier.width(6.dp))

                    Column {
                        Text(
                            "B I B L I O",
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = Color.White,
                            letterSpacing = 2.sp
                        )

                        Text(
                            "Scan Guide & History",
                            fontSize = 10.sp,
                            color = Color.White.copy(alpha = 0.6f)
                        )
                    }
                }

                Icon(
                    Icons.Default.AccountCircle,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(bottom = 90.dp)
            ) {

                item {
                    Text(
                        "Panduan & Riwayat Scan",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A)
                    )
                }

                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = Color.White.copy(alpha = 0.95f),
                        border = BorderStroke(1.dp, Color.White)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                "1. PANDUAN SCAN BARCODE (ISBN)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = Color(0xFF0F172A)
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            StepperItem(
                                "1",
                                "1. Cari Barcode",
                                "Temukan kode batang ISBN 10/13 di sampul belakang buku.",
                                Icons.Default.QrCodeScanner
                            )

                            StepperItem(
                                "2",
                                "2. Sejajarkan Kamera",
                                "Posisikan garis panduan tepat di atas kode batang.",
                                Icons.Default.CameraAlt
                            )

                            StepperItem(
                                "3",
                                "3. Fokus & Stabil",
                                "Jaga jarak ±15 cm di tempat terang, hindari bayangan.",
                                Icons.Default.CenterFocusWeak
                            )

                            StepperItem(
                                "4",
                                "4. Lihat Hasil",
                                "Data buku otomatis terambil dari Open Library API.",
                                Icons.Default.MenuBook,
                                true
                            )
                        }
                    }
                }

                item {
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
                                Text(
                                    "2. RIWAYAT SCAN TERAKHIR",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = Color(0xFF0F172A)
                                )

                                Surface(
                                    onClick = onClearAll,
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFFF1F5F9)
                                ) {
                                    Text(
                                        "Hapus Semua",
                                        fontSize = 11.sp,
                                        color = Color(0xFF64748B),
                                        modifier = Modifier.padding(
                                            horizontal = 8.dp,
                                            vertical = 4.dp
                                        )
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "Riwayat Sesi Ini",
                                    fontSize = 12.sp,
                                    color = Color(0xFF64748B)
                                )

                                Spacer(modifier = Modifier.width(6.dp))

                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFFE2E8F0)
                                ) {
                                    Text(
                                        "${historyItems.size} Buku",
                                        fontSize = 11.sp,
                                        color = Color(0xFF334155),
                                        modifier = Modifier.padding(
                                            horizontal = 6.dp,
                                            vertical = 2.dp
                                        )
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            if (historyItems.isEmpty()) {
                                Text(
                                    "Belum ada riwayat scan.",
                                    fontSize = 12.sp,
                                    color = Color(0xFF64748B)
                                )
                            }

                            historyItems.forEach { item ->
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color(0xFFF8FAFC),
                                    border = BorderStroke(
                                        1.dp,
                                        Color(0xFFE2E8F0)
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        AsyncImage(
                                            model = item.book.coverUrl.ifBlank { null },
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(44.dp, 60.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(Color(0xFFCBD5E1))
                                        )

                                        Spacer(modifier = Modifier.width(10.dp))

                                        Column(
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(
                                                item.book.title,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp,
                                                color = Color(0xFF0F172A)
                                            )

                                            Text(
                                                "Oleh ${item.book.author}",
                                                fontSize = 11.sp,
                                                color = Color(0xFF64748B)
                                            )

                                            Text(
                                                "ISBN: ${item.isbn}",
                                                fontSize = 10.sp,
                                                color = Color(0xFF64748B)
                                            )

                                            Text(
                                                item.timeAgo,
                                                fontSize = 10.sp,
                                                color = Color(0xFF94A3B8)
                                            )
                                        }

                                        OutlinedButton(
                                            onClick = {
                                                onBookDetailClick(item.book)
                                            },
                                            contentPadding = PaddingValues(
                                                horizontal = 8.dp,
                                                vertical = 2.dp
                                            ),
                                            modifier = Modifier.height(28.dp)
                                        ) {
                                            Text(
                                                "Buka Detail",
                                                fontSize = 10.sp,
                                                color = Color(0xFF0F172A)
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            Button(
                                onClick = {
                                    onTabSelect("Scan ISBN")
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = RoundedCornerShape(24.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF4F46E5)
                                )
                            ) {
                                Icon(
                                    Icons.Default.QrCodeScanner,
                                    contentDescription = null,
                                    tint = Color.White
                                )

                                Spacer(modifier = Modifier.width(8.dp))

                                Text(
                                    "Mulai Scan ISBN Baru",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(
                    bottom = 20.dp,
                    start = 20.dp,
                    end = 20.dp
                )
        ) {
            FloatingBottomNav(
                activeTab = activeTab,
                onTabSelect = onTabSelect
            )
        }
    }
}

// =============================================================
// STEPPER ITEM
// =============================================================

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
                Text(
                    number,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = Color(0xFF3730A3)
                )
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
            Text(
                title,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = Color(0xFF0F172A)
            )

            Text(
                desc,
                fontSize = 11.sp,
                color = Color(0xFF64748B)
            )
        }

        Icon(
            icon,
            contentDescription = null,
            tint = Color(0xFF64748B),
            modifier = Modifier.size(20.dp)
        )
    }
}

// =============================================================
// FLOATING BOTTOM NAVIGATION
// =============================================================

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
                onClick = {
                    onTabSelect("Cari Buku")
                }
            )

            NavItem(
                icon = Icons.Default.QrCodeScanner,
                label = "Scan ISBN",
                isSelected = activeTab == "Scan ISBN",
                onClick = {
                    onTabSelect("Scan ISBN")
                }
            )

            NavItem(
                icon = Icons.Default.MenuBook,
                label = "Panduan & Riwayat",
                isSelected = activeTab == "Panduan & Riwayat" ||
                        activeTab == "Scan & Panduan",
                onClick = {
                    onTabSelect("Panduan & Riwayat")
                }
            )
        }
    }
}

// =============================================================
// NAV ITEM
// =============================================================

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
                modifier = Modifier.padding(
                    horizontal = 14.dp,
                    vertical = 8.dp
                ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    icon,
                    contentDescription = label,
                    tint = Color(0xFF4F46E5),
                    modifier = Modifier.size(20.dp)
                )

                Spacer(modifier = Modifier.width(6.dp))

                Text(
                    label,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF4F46E5)
                )
            }
        }
    } else {
        IconButton(onClick = onClick) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    icon,
                    contentDescription = label,
                    tint = Color(0xFF64748B),
                    modifier = Modifier.size(20.dp)
                )

                Text(
                    label,
                    fontSize = 10.sp,
                    color = Color(0xFF64748B)
                )
            }
        }
    }
}
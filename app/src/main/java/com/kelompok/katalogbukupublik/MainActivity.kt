package com.kelompok.katalogbukupublik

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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage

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
    val synopsis: String = "Laskar Pelangi mengisahkan perjuangan sepuluh anak di Belitong dalam mempertahankan hak mereka untuk belajar di sekolah sederhana SD Muhammadiyah Gantong. Penuh haru, humor, dan keteguhan hati, karya fenomenal Andrea Hirata ini telah diterbitkan dalam belasan edisi dan diterjemahkan secara internasional."
)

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
    var currentScreen by remember { mutableStateOf<Screen>(Screen.Splash) }
    var searchQuery by remember { mutableStateOf("Laskar Pelangi") }
    var selectedCategory by remember { mutableStateOf("Semua") }

    val sampleBooks = remember {
        listOf(
            Book(
                id = 1,
                title = "Laskar Pelangi",
                author = "Andrea Hirata",
                year = "2005",
                editions = "14 Edisi",
                isbn = "979-3062-79-7",
                coverUrl = "https://covers.openlibrary.org/b/isbn/9789793062791-M.jpg",
                language = "Indonesia / English",
                format = "Ebook & Cetak",
                synopsis = "Laskar Pelangi mengisahkan perjuangan sepuluh anak di Belitong dalam mempertahankan hak mereka untuk belajar di sekolah sederhana SD Muhammadiyah Gantong. Penuh haru, humor, dan keteguhan hati, karya fenomenal Andrea Hirata ini telah diterbitkan dalam belasan edisi dan diterjemahkan secara internasional."
            ),
            Book(
                id = 2,
                title = "The Great Gatsby",
                author = "F. Scott Fitzgerald",
                year = "1925",
                editions = "14 Edisi",
                isbn = "9780743273565",
                coverUrl = "https://covers.openlibrary.org/b/isbn/9780743273565-M.jpg",
                language = "English",
                format = "Ebook & Cetak",
                synopsis = "The Great Gatsby is a 1925 novel by American writer F. Scott Fitzgerald. Set in the Jazz Age on Long Island, near New York City, the novel depicts first-person narrator Nick Carraway's interactions with mysterious millionaire Jay Gatsby and Gatsby's obsession to reunite with his former lover, Daisy Buchanan."
            ),
            Book(
                id = 3,
                title = "To Kill a Mockingbird",
                author = "Harper Lee",
                year = "1960",
                editions = "14 Edisi",
                isbn = "9780446310789",
                coverUrl = "https://covers.openlibrary.org/b/isbn/9780446310789-M.jpg",
                language = "English",
                format = "Ebook & Cetak",
                synopsis = "To Kill a Mockingbird is a novel by the American author Harper Lee. Published in 1960, it was instantly successful and became a classic of modern American literature."
            )
        )
    }

    var scanHistory = remember {
        mutableStateOf(
            listOf(
                ScanHistoryItem(sampleBooks[0], "Baru saja • 14:32", "9789793062791"),
                ScanHistoryItem(sampleBooks[1], "3 menit lalu", "9780743273565"),
                ScanHistoryItem(sampleBooks[2], "10 menit lalu", "9780446310789")
            )
        )
    }

    val filteredBooks = if (searchQuery.isBlank()) {
        sampleBooks
    } else {
        sampleBooks.filter {
            it.title.contains(searchQuery, ignoreCase = true) ||
                    it.author.contains(searchQuery, ignoreCase = true)
        }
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
                    books = filteredBooks,
                    onBookClick = { book -> currentScreen = Screen.Detail(book) },
                    onGuideClick = { currentScreen = Screen.GuideHistory },
                    activeTab = "Cari Buku",
                    onTabSelect = { tab ->
                        if (tab == "Panduan & Riwayat" || tab == "Scan ISBN") {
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
                    historyItems = scanHistory.value,
                    onBackClick = { currentScreen = Screen.Catalog },
                    onBookDetailClick = { book -> currentScreen = Screen.Detail(book) },
                    onClearAll = { scanHistory.value = emptyList() },
                    activeTab = "Scan & Panduan",
                    onTabSelect = { tab ->
                        if (tab == "Cari Buku") {
                            currentScreen = Screen.Catalog
                        }
                    }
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
                moveTo(w * 0.22f, h * 0.15f)
                cubicTo(w * 0.85f, h * 0.15f, w * 0.85f, h * 0.48f, w * 0.22f, h * 0.48f)
            }
            drawPath(path = path1, color = Color.White, style = Stroke(width = strokeW, cap = androidx.compose.ui.graphics.StrokeCap.Round))

            // Bottom Curve
            val path2 = Path().apply {
                moveTo(w * 0.22f, h * 0.48f)
                cubicTo(w * 0.92f, h * 0.48f, w * 0.92f, h * 0.85f, w * 0.22f, h * 0.85f)
            }
            drawPath(path = path2, color = Color.White, style = Stroke(width = strokeW, cap = androidx.compose.ui.graphics.StrokeCap.Round))

            // Inner page arcs
            val path3 = Path().apply {
                moveTo(w * 0.38f, h * 0.3f)
                cubicTo(w * 0.65f, h * 0.3f, w * 0.65f, h * 0.45f, w * 0.38f, h * 0.45f)
            }
            drawPath(path = path3, color = Color.White.copy(alpha = 0.8f), style = Stroke(width = strokeW * 0.7f))

            val path4 = Path().apply {
                moveTo(w * 0.38f, h * 0.55f)
                cubicTo(w * 0.7f, h * 0.55f, w * 0.7f, h * 0.72f, w * 0.38f, h * 0.72f)
            }
            drawPath(path = path4, color = Color.White.copy(alpha = 0.8f), style = Stroke(width = strokeW * 0.7f))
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
                        Color(0xFF1B2438),
                        Color(0xFF121726)
                    )
                )
            )
            .clickable { onStartClick() },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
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

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 32.dp)
        ) {
            Text(
                text = "Open Library Catalog Companion",
                fontSize = 12.sp,
                color = Color.White.copy(alpha = 0.4f)
            )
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
                        onClick = { },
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

            // Status Pill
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
                        text = "12 buku ditemukan untuk \"$searchQuery\"",
                        fontSize = 11.sp,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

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

@Composable
fun BiblioBookCard(book: Book, onDetailClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(4.dp, RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        color = Color.White.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, Color.White)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Book Cover Image
            AsyncImage(
                model = book.coverUrl,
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
                            text = "Tahun: ${book.year}",
                            fontSize = 11.sp,
                            color = Color(0xFF475569),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFF1F5F9)
                    ) {
                        Text(
                            text = book.editions,
                            fontSize = 11.sp,
                            color = Color(0xFF475569),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onDetailClick,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier.height(30.dp)
                ) {
                    Text("Lihat Detail ->", fontSize = 11.sp, color = Color(0xFF0F172A))
                }
            }
        }
    }
}

// -------------------------------------------------------------
// Screen 3: Detail Buku Screen
// -------------------------------------------------------------
@Composable
fun BiblioDetailScreen(book: Book, onBackClick: () -> Unit) {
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
                        onClick = { },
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
                                Text("Riwayat Sesi Ini", fontSize = 12.sp, color = Color(0xFF64748B))
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(shape = RoundedCornerShape(10.dp), color = Color(0xFFE2E8F0)) {
                                    Text("${historyItems.size} Buku", fontSize = 11.sp, color = Color(0xFF334155), modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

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

                            Spacer(modifier = Modifier.height(16.dp))

                            Button(
                                onClick = { },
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

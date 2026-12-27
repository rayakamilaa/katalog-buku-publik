package com.kelompok.katalogbukupublik

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class Book(
    val id: Int,
    val title: String,
    val author: String,
    val year: String,
    val editions: String,
    val language: String = "Indonesia / English",
    val format: String = "Ebook / Cetak",
    val synopsis: String = "Laskar Pelangi adalah bidayyta yang sedang niggui umban senangnya, pertinpangan yang berkana dai Andrea Hirata, dengan Pemany anata, satunya, ambat lenomen asi. Format dibuli hingan Tahun, 2005. Duan ramu drebalikan oleh litera sham sampuli ketiwaan dan hingan Indonesia."
)

sealed class Screen {
    object Search : Screen()
    data class Detail(val book: Book) : Screen()
    object GuideHistory : Screen()
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = Color(0xFF1E3A8A),
                    surface = Color.White,
                    background = Color(0xFFF8FAFC),
                    onSurface = Color(0xFF1E293B)
                )
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    KatalogBukuApp()
                }
            }
        }
    }
}

@Composable
fun KatalogBukuApp() {
    var currentScreen by remember { mutableStateOf<Screen>(Screen.Search) }
    var searchQuery by remember { mutableStateOf("") }
    val sampleBooks = remember {
        listOf(
            Book(1, "Laskar Pelangi", "Andrea Hirata", "2005", "14 Edisi"),
            Book(2, "The Great Gatsby", "F. Scott Fitzgerald", "1925", "14 Edisi", "English", "Ebook / Cetak", "The Great Gatsby is a 1925 novel by American writer F. Scott Fitzgerald. Set in the Jazz Age on Long Island, near New York City, the novel depicts first-person narrator Nick Carraway's interactions with mysterious millionaire Jay Gatsby and Gatsby's obsession to reunite with his former lover, Daisy Buchanan."),
            Book(3, "To Kill a Mockingbird", "Harper Lee", "1960", "14 Edisi", "English", "Ebook / Cetak", "To Kill a Mockingbird is a novel by the American author Harper Lee. It was published in 1960 and was instantly successful. In the United States, it is widely read in high schools and middle schools.")
        )
    }
    var searchHistory = remember { mutableStateOf(listOf("Laskar Pelangi", "The Great Gatsby", "Andrea Hirata")) }

    val filteredBooks = if (searchQuery.isBlank()) {
        sampleBooks
    } else {
        sampleBooks.filter {
            it.title.contains(searchQuery, ignoreCase = true) ||
                    it.author.contains(searchQuery, ignoreCase = true)
        }
    }

    Scaffold(
        bottomBar = {
            if (currentScreen is Screen.Search || currentScreen is Screen.GuideHistory) {
                NavigationBar(
                    containerColor = Color.White,
                    tonalElevation = 8.dp
                ) {
                    NavigationBarItem(
                        icon = { Icon(Icons.Default.Search, contentDescription = "Cari Buku") },
                        label = { Text("Cari Buku") },
                        selected = currentScreen is Screen.Search,
                        onClick = { currentScreen = Screen.Search }
                    )
                    NavigationBarItem(
                        icon = { Icon(Icons.Default.MenuBook, contentDescription = "Panduan & Riwayat") },
                        label = { Text("Panduan & Riwayat") },
                        selected = currentScreen is Screen.GuideHistory,
                        onClick = { currentScreen = Screen.GuideHistory }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when (val screen = currentScreen) {
                is Screen.Search -> {
                    SearchScreen(
                        searchQuery = searchQuery,
                        onQueryChange = { searchQuery = it },
                        onSearchClick = {
                            if (searchQuery.isNotBlank() && !searchHistory.value.contains(searchQuery)) {
                                searchHistory.value = listOf(searchQuery) + searchHistory.value
                            }
                        },
                        books = filteredBooks,
                        totalCount = sampleBooks.size,
                        onBookClick = { book -> currentScreen = Screen.Detail(book) },
                        onGuideHistoryClick = { currentScreen = Screen.GuideHistory }
                    )
                }
                is Screen.Detail -> {
                    BookDetailScreen(
                        book = screen.book,
                        onBackClick = { currentScreen = Screen.Search }
                    )
                }
                is Screen.GuideHistory -> {
                    GuideHistoryScreen(
                        historyList = searchHistory.value,
                        onBackClick = { currentScreen = Screen.Search },
                        onHistoryItemClick = { keyword ->
                            searchQuery = keyword
                            currentScreen = Screen.Search
                        },
                        onClearHistory = {
                            searchHistory.value = emptyList()
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun SearchScreen(
    searchQuery: String,
    onQueryChange: (String) -> Unit,
    onSearchClick: () -> Unit,
    books: List<Book>,
    totalCount: Int,
    onBookClick: (Book) -> Unit,
    onGuideHistoryClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF8FAFC))
            .padding(16.dp)
    ) {
        // Top Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Katalog Buku Publik",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF0F172A)
            )
            OutlinedButton(
                onClick = onGuideHistoryClick,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, Color(0xFFCBD5E1))
            ) {
                Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color(0xFF475569))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Panduan & Riwayat", fontSize = 12.sp, color = Color(0xFF334155))
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Cari data buku dari Open Library API",
            fontSize = 14.sp,
            color = Color(0xFF64748B)
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Search Bar Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onQueryChange,
                placeholder = { Text("Ketik judul buku atau nama penulis...", fontSize = 13.sp) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp),
                shape = RoundedCornerShape(8.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedBorderColor = Color(0xFFCBD5E1),
                    focusedBorderColor = Color(0xFF3B82F6)
                ),
                singleLine = true
            )
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = onSearchClick,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.height(56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE2E8F0))
            ) {
                Text("CARI", color = Color(0xFF1E293B), fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Result Status Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, Color(0xFFE2E8F0))
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = "Hasil Pencarian (${books.size} buku ditemukan)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = Color(0xFF1E293B)
                )
                Text(
                    text = "oru placeholder status",
                    fontSize = 11.sp,
                    color = Color(0xFF64748B)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Book List
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(books) { book ->
                BookItemCard(book = book, onDetailClick = { onBookClick(book) })
            }
        }
    }
}

@Composable
fun BookItemCard(book: Book, onDetailClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Thumbnail placeholder
            Box(
                modifier = Modifier
                    .size(70.dp, 90.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFFE2E8F0)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.MenuBook, contentDescription = null, tint = Color(0xFF64748B))
                    Text("Sampul", fontSize = 10.sp, color = Color(0xFF64748B))
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = book.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = Color(0xFF0F172A)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Penulis: ${book.author}",
                    fontSize = 12.sp,
                    color = Color(0xFF475569)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = Color(0xFFF1F5F9)
                ) {
                    Text(
                        text = "Tahun Terbit: ${book.year}",
                        fontSize = 11.sp,
                        color = Color(0xFF334155),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = book.editions,
                        fontSize = 11.sp,
                        color = Color(0xFF64748B)
                    )
                    OutlinedButton(
                        onClick = onDetailClick,
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.height(30.dp)
                    ) {
                        Text("Lihat Detail ->", fontSize = 11.sp, color = Color(0xFF1E3A8A))
                    }
                }
            }
        }
    }
}

@Composable
fun BookDetailScreen(book: Book, onBackClick: () -> Unit) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF8FAFC))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onBackClick) {
                    Icon(Icons.Default.ArrowBack, contentDescription = null, tint = Color(0xFF1E3A8A))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Kembali ke Cari Buku", fontSize = 13.sp, color = Color(0xFF1E3A8A))
                }
                Text(
                    text = "Detail Buku",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = Color(0xFF0F172A)
                )
                IconButton(onClick = { }) {
                    Icon(Icons.Default.Share, contentDescription = "Share", tint = Color(0xFF475569))
                }
            }
        }

        item {
            // Large Cover Placeholder Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(120.dp, 160.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFFE2E8F0)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.MenuBook, contentDescription = null, modifier = Modifier.size(36.dp), tint = Color(0xFF64748B))
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Sampul Buku", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF475569))
                            Text("(Placeholder / Gambar API)", fontSize = 10.sp, color = Color(0xFF64748B))
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = book.title,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A)
                    )
                    Text(
                        text = "Penulis: ${book.author}",
                        fontSize = 14.sp,
                        color = Color(0xFF475569)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFFE0E7FF)
                    ) {
                        Text(
                            text = "Sumber: Open Library API (Data Publik)",
                            fontSize = 11.sp,
                            color = Color(0xFF3730A3),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        item {
            // 2x2 Grid Info Cards
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    InfoGridCard(modifier = Modifier.weight(1f), title = "Tahun Terbit", value = book.year)
                    InfoGridCard(modifier = Modifier.weight(1f), title = "Jumlah Edisi", value = book.editions)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    InfoGridCard(modifier = Modifier.weight(1f), title = "Bahasa", value = book.language)
                    InfoGridCard(modifier = Modifier.weight(1f), title = "Format Terbit", value = book.format)
                }
            }
        }

        item {
            // Synopsis Section
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Sinopsis / Informasi Buku",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = Color(0xFF0F172A)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = book.synopsis,
                        fontSize = 13.sp,
                        color = Color(0xFF334155),
                        lineHeight = 18.sp
                    )
                }
            }
        }

        item {
            // Action Buttons
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, Color(0xFFCBD5E1))
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(vertical = 4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color(0xFF1E3A8A))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Buka di Web Open Library (Eksternal)", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF1E3A8A))
                        }
                        Text("(Membuka browser untuk detail lebih lanjut)", fontSize = 10.sp, color = Color(0xFF64748B))
                    }
                }

                Button(
                    onClick = onBackClick,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE2E8F0))
                ) {
                    Icon(Icons.Default.ArrowBack, contentDescription = null, tint = Color(0xFF1E293B), modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Kembali ke Daftar Buku", color = Color(0xFF1E293B), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
fun InfoGridCard(modifier: Modifier = Modifier, title: String, value: String) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(text = title, fontSize = 11.sp, color = Color(0xFF64748B))
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = value, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF0F172A))
        }
    }
}

@Composable
fun GuideHistoryScreen(
    historyList: List<String>,
    onBackClick: () -> Unit,
    onHistoryItemClick: (String) -> Unit,
    onClearHistory: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF8FAFC))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onBackClick) {
                    Icon(Icons.Default.ArrowBack, contentDescription = null, tint = Color(0xFF1E3A8A))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Kembali ke Cari Buku", fontSize = 13.sp, color = Color(0xFF1E3A8A))
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Panduan & Riwayat",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF0F172A),
                modifier = Modifier.padding(start = 8.dp)
            )
        }

        item {
            // Card 1: Panduan Penggunaan Aplikasi
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "1. Panduan Penggunaan Aplikasi",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = Color(0xFF0F172A)
                    )
                    GuideItemRow(icon = Icons.Default.Search, title = "Cari Buku:", desc = "Ketik judul buku atau penulis lalu tekan tombol Cari.")
                    GuideItemRow(icon = Icons.Default.MenuBook, title = "Lihat Detail:", desc = "Klik tombol Lihat Detail pada daftar buku.")
                    GuideItemRow(icon = Icons.Default.OpenInNew, title = "Buka Web:", desc = "Tekan Buka di Web untuk mengakses Open Library.")
                    GuideItemRow(icon = Icons.Default.Warning, title = "Koneksi Gagal:", desc = "Jika internet mati, tekan tombol Coba Lagi.")
                }
            }
        }

        item {
            // Card 2: Riwayat Pencarian (Sesi Ini)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "2. Riwayat Pencarian (Sesi Ini)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = Color(0xFF0F172A)
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    if (historyList.isEmpty()) {
                        Text(text = "Belum ada riwayat pencarian.", fontSize = 12.sp, color = Color(0xFF64748B))
                    } else {
                        historyList.forEach { keyword ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onHistoryItemClick(keyword) }
                                    .padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color(0xFF64748B))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(text = keyword, fontSize = 13.sp, color = Color(0xFF1E293B))
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(text = "Cari Lagi", fontSize = 12.sp, color = Color(0xFF1E3A8A))
                                    Icon(Icons.Default.ChevronRight, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color(0xFF1E3A8A))
                                }
                            }
                            HorizontalDivider(color = Color(0xFFF1F5F9))
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Klik kata kunci untuk mencari kembali.",
                        fontSize = 11.sp,
                        color = Color(0xFF64748B)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = onClearHistory,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, Color(0xFFCBD5E1))
                    ) {
                        Text("Hapus Riwayat Sesi", fontSize = 13.sp, color = Color(0xFF1E293B))
                    }
                }
            }
        }

        item {
            // Card 3: Tentang Aplikasi & Sumber Data
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "3. Tentang Aplikasi & Sumber Data",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = Color(0xFF0F172A)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = "Aplikasi: Katalog Buku Publik v1.0", fontSize = 13.sp, color = Color(0xFF334155))
                    Text(text = "Sumber Data: Open Library API (openlibrary.org)", fontSize = 13.sp, color = Color(0xFF334155))
                    Text(text = "Pengembang: Raya Kamila, Putri Cahaya R, Nadzifa Alyanda P", fontSize = 13.sp, color = Color(0xFF334155))
                }
            }
        }
    }
}

@Composable
fun GuideItemRow(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, desc: String) {
    Row(verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxWidth()) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp), tint = Color(0xFF475569))
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(
                text = title,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = Color(0xFF1E293B)
            )
            Text(
                text = desc,
                fontSize = 12.sp,
                color = Color(0xFF64748B)
            )
        }
    }
}
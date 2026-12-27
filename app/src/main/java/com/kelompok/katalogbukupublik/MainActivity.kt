
package com.kelompok.katalogbukupublik

import android.content.Intent
import android.net.Uri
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
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch

data class Book(
    val id: Int,
    val title: String,
    val author: String,
    val year: String,
    val editions: String,
    val language: String = "Tidak tersedia",
    val format: String = "Tidak tersedia",
    val synopsis: String = "Informasi sinopsis belum tersedia."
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
    var books by remember { mutableStateOf(listOf<Book>()) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var searchJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }

    val context = LocalContext.current

    val searchHistory = remember {
        mutableStateOf(listOf<String>())
    }

    val repository = remember {
        com.kelompok.katalogbukupublik.data.repository.BookRepository()
    }

    val scope = rememberCoroutineScope()

    fun search(keyword: String) {
        if (keyword.isBlank()) return

        searchJob?.cancel()

        searchJob = scope.launch {
            isLoading = true
            errorMessage = null
            books = emptyList()

            if (!searchHistory.value.contains(keyword)) {
                searchHistory.value = listOf(keyword) + searchHistory.value
            }

            try {
                repository.searchBooks(keyword)
                    .onSuccess { result ->
                        books = result.mapIndexed { index, item ->
                            Book(
                                id = index,
                                title = item.title ?: "Tanpa judul",
                                author = item.authors?.joinToString()
                                    ?: "Tidak diketahui",
                                year = item.firstPublishYear?.toString() ?: "-",
                                editions = "${item.editionCount ?: 0} Edisi",
                                language = "Tidak tersedia",
                                format = "Tidak tersedia",
                                synopsis = "Informasi sinopsis belum tersedia."
                            )
                        }

                        if (books.isEmpty()) {
                            errorMessage = "Buku tidak ditemukan."
                        }
                    }
                    .onFailure {
                        errorMessage =
                            "Gagal mengambil data. Periksa koneksi internet."
                    }
            } finally {
                isLoading = false
            }
        }
    }

    Scaffold(
        bottomBar = {
            if (currentScreen !is Screen.Detail) {
                NavigationBar(containerColor = Color.White) {
                    NavigationBarItem(
                        icon = {
                            Icon(Icons.Default.Search, contentDescription = null)
                        },
                        label = { Text("Cari Buku") },
                        selected = currentScreen is Screen.Search,
                        onClick = {
                            currentScreen = Screen.Search
                        }
                    )

                    NavigationBarItem(
                        icon = {
                            Icon(Icons.Default.MenuBook, contentDescription = null)
                        },
                        label = { Text("Panduan & Riwayat") },
                        selected = currentScreen is Screen.GuideHistory,
                        onClick = {
                            currentScreen = Screen.GuideHistory
                        }
                    )
                }
            }
        }
    ) { innerPadding ->

        Box(modifier = Modifier.padding(innerPadding)) {

            when (val screen = currentScreen) {

                is Screen.Search -> Column {

                    if (isLoading) {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    errorMessage?.let { message ->
                        Text(
                            text = message,
                            color = Color.Red,
                            modifier = Modifier.padding(12.dp)
                        )

                        Button(
                            onClick = { search(searchQuery) }
                        ) {
                            Text("Coba Lagi")
                        }
                    }

                    SearchScreen(
                        searchQuery = searchQuery,
                        onQueryChange = { searchQuery = it },
                        onSearchClick = { search(searchQuery) },
                        books = books,
                        totalCount = books.size,
                        onBookClick = {
                            currentScreen = Screen.Detail(it)
                        },
                        onGuideHistoryClick = {
                            currentScreen = Screen.GuideHistory
                        }
                    )
                }

                is Screen.Detail -> {
                    BookDetailScreen(
                        book = screen.book,
                        onBackClick = {
                            currentScreen = Screen.Search
                        },
                        onOpenLibraryClick = {
                            val url =
                                "https://openlibrary.org/search?q=${Uri.encode(screen.book.title)}"

                            val intent = Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse(url)
                            )

                            try {
                                context.startActivity(intent)
                            } catch (e: Exception) {
                                errorMessage =
                                    "Tidak dapat membuka browser."
                            }
                        }
                    )
                }

                is Screen.GuideHistory -> {
                    GuideHistoryScreen(
                        historyList = searchHistory.value,
                        onBackClick = {
                            currentScreen = Screen.Search
                        },
                        onHistoryItemClick = {
                            searchQuery = it
                            currentScreen = Screen.Search
                            search(it)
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
                Icon(
                    Icons.Default.Info,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = Color(0xFF475569)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    "Panduan & Riwayat",
                    fontSize = 12.sp,
                    color = Color(0xFF334155)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Cari data buku dari Open Library API",
            fontSize = 14.sp,
            color = Color(0xFF64748B)
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onQueryChange,
                placeholder = {
                    Text(
                        "Ketik judul buku atau nama penulis...",
                        fontSize = 13.sp
                    )
                },
                leadingIcon = {
                    Icon(Icons.Default.Search, contentDescription = null)
                },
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
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFE2E8F0)
                )
            ) {
                Text(
                    "CARI",
                    color = Color(0xFF1E293B),
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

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
                    text = "Sumber: Open Library API",
                    fontSize = 11.sp,
                    color = Color(0xFF64748B)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(books) { book ->
                BookItemCard(
                    book = book,
                    onDetailClick = { onBookClick(book) }
                )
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
            Box(
                modifier = Modifier
                    .size(70.dp, 90.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFFE2E8F0)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Default.MenuBook,
                        contentDescription = null,
                        tint = Color(0xFF64748B)
                    )
                    Text(
                        "Sampul",
                        fontSize = 10.sp,
                        color = Color(0xFF64748B)
                    )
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
                        modifier = Modifier.padding(
                            horizontal = 6.dp,
                            vertical = 2.dp
                        )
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
                        contentPadding = PaddingValues(
                            horizontal = 8.dp,
                            vertical = 4.dp
                        ),
                        modifier = Modifier.height(30.dp)
                    ) {
                        Text(
                            "Lihat Detail ->",
                            fontSize = 11.sp,
                            color = Color(0xFF1E3A8A)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BookDetailScreen(
    book: Book,
    onBackClick: () -> Unit,
    onOpenLibraryClick: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF8FAFC))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onBackClick) {
                    Icon(
                        Icons.Default.ArrowBack,
                        contentDescription = null,
                        tint = Color(0xFF1E3A8A)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        "Kembali ke Cari Buku",
                        fontSize = 13.sp,
                        color = Color(0xFF1E3A8A)
                    )
                }

                Text(
                    text = "Detail Buku",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = Color(0xFF0F172A)
                )

                IconButton(onClick = { }) {
                    Icon(
                        Icons.Default.Share,
                        contentDescription = "Share",
                        tint = Color(0xFF475569)
                    )
                }
            }
        }

        item {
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
                            Icon(
                                Icons.Default.MenuBook,
                                contentDescription = null,
                                modifier = Modifier.size(36.dp),
                                tint = Color(0xFF64748B)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "Sampul Buku",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF475569)
                            )
                            Text(
                                "(Placeholder / Gambar API)",
                                fontSize = 10.sp,
                                color = Color(0xFF64748B)
                            )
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
                            modifier = Modifier.padding(
                                horizontal = 12.dp,
                                vertical = 4.dp
                            )
                        )
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    InfoGridCard(
                        modifier = Modifier.weight(1f),
                        title = "Tahun Terbit",
                        value = book.year
                    )
                    InfoGridCard(
                        modifier = Modifier.weight(1f),
                        title = "Jumlah Edisi",
                        value = book.editions
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    InfoGridCard(
                        modifier = Modifier.weight(1f),
                        title = "Bahasa",
                        value = book.language
                    )
                    InfoGridCard(
                        modifier = Modifier.weight(1f),
                        title = "Format Terbit",
                        value = book.format
                    )
                }
            }
        }

        item {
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
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onOpenLibraryClick,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, Color(0xFFCBD5E1))
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = Color(0xFF1E3A8A)
                            )

                            Spacer(modifier = Modifier.width(6.dp))

                            Text(
                                "Buka di Web Open Library (Eksternal)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = Color(0xFF1E3A8A)
                            )
                        }

                        Text(
                            "(Membuka browser untuk detail lebih lanjut)",
                            fontSize = 10.sp,
                            color = Color(0xFF64748B)
                        )
                    }
                }

                Button(
                    onClick = onBackClick,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFE2E8F0)
                    )
                ) {
                    Icon(
                        Icons.Default.ArrowBack,
                        contentDescription = null,
                        tint = Color(0xFF1E293B),
                        modifier = Modifier.size(16.dp)
                    )

                    Spacer(modifier = Modifier.width(6.dp))

                    Text(
                        "Kembali ke Daftar Buku",
                        color = Color(0xFF1E293B),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }
        }
    }
}

@Composable
fun InfoGridCard(
    modifier: Modifier = Modifier,
    title: String,
    value: String
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = title,
                fontSize = 11.sp,
                color = Color(0xFF64748B)
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = value,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = Color(0xFF0F172A)
            )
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onBackClick) {
                    Icon(
                        Icons.Default.ArrowBack,
                        contentDescription = null,
                        tint = Color(0xFF1E3A8A)
                    )

                    Spacer(modifier = Modifier.width(4.dp))

                    Text(
                        "Kembali ke Cari Buku",
                        fontSize = 13.sp,
                        color = Color(0xFF1E3A8A)
                    )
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
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "1. Panduan Penggunaan Aplikasi",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = Color(0xFF0F172A)
                    )

                    GuideItemRow(
                        Icons.Default.Search,
                        "Cari Buku:",
                        "Ketik judul buku atau penulis lalu tekan tombol Cari."
                    )

                    GuideItemRow(
                        Icons.Default.MenuBook,
                        "Lihat Detail:",
                        "Klik tombol Lihat Detail pada daftar buku."
                    )

                    GuideItemRow(
                        Icons.Default.OpenInNew,
                        "Buka Web:",
                        "Tekan Buka di Web untuk mengakses Open Library."
                    )

                    GuideItemRow(
                        Icons.Default.Warning,
                        "Koneksi Gagal:",
                        "Jika internet mati, tekan tombol Coba Lagi."
                    )
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "2. Riwayat Pencarian (Sesi Ini)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = Color(0xFF0F172A)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    if (historyList.isEmpty()) {
                        Text(
                            "Belum ada riwayat pencarian.",
                            fontSize = 12.sp,
                            color = Color(0xFF64748B)
                        )
                    } else {
                        historyList.forEach { keyword ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onHistoryItemClick(keyword)
                                    }
                                    .padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Default.History,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                        tint = Color(0xFF64748B)
                                    )

                                    Spacer(modifier = Modifier.width(8.dp))

                                    Text(
                                        keyword,
                                        fontSize = 13.sp,
                                        color = Color(0xFF1E293B)
                                    )
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        "Cari Lagi",
                                        fontSize = 12.sp,
                                        color = Color(0xFF1E3A8A)
                                    )

                                    Icon(
                                        Icons.Default.ChevronRight,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = Color(0xFF1E3A8A)
                                    )
                                }
                            }

                            HorizontalDivider(color = Color(0xFFF1F5F9))
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        "Klik kata kunci untuk mencari kembali.",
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
                        Text(
                            "Hapus Riwayat Sesi",
                            fontSize = 13.sp,
                            color = Color(0xFF1E293B)
                        )
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "3. Tentang Aplikasi & Sumber Data",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = Color(0xFF0F172A)
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        "Aplikasi: Katalog Buku Publik v1.0",
                        fontSize = 13.sp,
                        color = Color(0xFF334155)
                    )

                    Text(
                        "Sumber Data: Open Library API (openlibrary.org)",
                        fontSize = 13.sp,
                        color = Color(0xFF334155)
                    )

                    Text(
                        "Pengembang: Raya Kamila, Putri Cahaya R, Nadzifa Alyanda P",
                        fontSize = 13.sp,
                        color = Color(0xFF334155)
                    )
                }
            }
        }
    }
}

@Composable
fun GuideItemRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    desc: String
) {
    Row(
        verticalAlignment = Alignment.Top,
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(
            icon,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = Color(0xFF475569)
        )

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

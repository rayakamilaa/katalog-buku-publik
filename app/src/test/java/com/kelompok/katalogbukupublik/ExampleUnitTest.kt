
package com.kelompok.katalogbukupublik

import com.kelompok.katalogbukupublik.data.remote.RetrofitClient
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun searchBooks_returnsDataFromOpenLibrary() = runBlocking {
        val response = RetrofitClient.instance.searchBooks("Harry Potter")

        assertTrue(
            "Jumlah buku yang ditemukan seharusnya lebih dari 0",
            response.books.isNotEmpty()
        )

        println("Jumlah hasil: ${response.numFound}")
        println("Judul buku pertama: ${response.books.first().title}")
    }
}

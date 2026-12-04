package com.example

import com.example.data.remote.LedgerEntryItem
import com.example.util.ReportExporter
import org.junit.Assert.assertEquals
import org.junit.Test

class ExampleUnitTest {

  @Test
  fun `computeLedgerTotals includes settled debt and deducts HPP and expenses`() {
    val entries = listOf(
      LedgerEntryItem(
        id = "1",
        userId = "u1",
        title = "Kopi Susu",
        category = "Minuman",
        entryType = "INCOME",
        paymentMethod = "QRIS",
        amountIdr = 50_000L,
        costIdr = 20_000L,
        settled = true,
        decryptedNote = "",
        isE2eEncrypted = false,
        createdAtMs = 1L,
        synced = true
      ),
      LedgerEntryItem(
        id = "2",
        userId = "u1",
        title = "Beli Es Batu",
        category = "Operasional",
        entryType = "EXPENSE",
        paymentMethod = "TUNAI",
        amountIdr = 10_000L,
        costIdr = 0L,
        settled = true,
        decryptedNote = "",
        isE2eEncrypted = false,
        createdAtMs = 2L,
        synced = true
      ),
      LedgerEntryItem(
        id = "3",
        userId = "u1",
        title = "Kasbon Pak Budi",
        category = "Kasbon",
        entryType = "DEBT",
        paymentMethod = "QRIS",
        amountIdr = 30_000L,
        costIdr = 0L,
        settled = true,
        decryptedNote = "",
        isE2eEncrypted = false,
        createdAtMs = 3L,
        synced = true
      ),
      LedgerEntryItem(
        id = "4",
        userId = "u1",
        title = "Kasbon Ibu Ani",
        category = "Kasbon",
        entryType = "DEBT",
        paymentMethod = "TUNAI",
        amountIdr = 25_000L,
        costIdr = 0L,
        settled = false,
        decryptedNote = "",
        isE2eEncrypted = false,
        createdAtMs = 4L,
        synced = false
      )
    )

    val totals = ReportExporter.computeLedgerTotals(entries)
    assertEquals(80_000L, totals.incomeTotal)
    assertEquals(30_000L, totals.expenseTotal)
    assertEquals(50_000L, totals.netProfit)
    assertEquals(25_000L, totals.debtOpenTotal)
  }

  @Test
  fun `csvEscape neutralizes formula prefixes and quotes`() {
    assertEquals("\"'=SUM(A1:A2)\"", ReportExporter.csvEscape("=SUM(A1:A2)"))
    assertEquals("\"Kopi \"\"Mantap\"\"\"", ReportExporter.csvEscape("Kopi \"Mantap\""))
  }
}

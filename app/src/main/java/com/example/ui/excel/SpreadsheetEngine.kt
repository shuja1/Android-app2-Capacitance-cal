package com.example.ui.excel

import com.example.ui.model.CalculationRecord
import org.w3c.dom.Element
import org.w3c.dom.Node
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.math.max

data class ExcelSheet(
    val name: String,
    val rows: List<List<String>>,
)

data class ParsedSpreadsheet(
    val fileName: String,
    val sheets: List<ExcelSheet>,
) {
    val firstSheetRows: List<List<String>>
        get() = sheets.firstOrNull()?.rows.orEmpty()
}

/**
 * Self-contained Office Open XML (.xlsx) and delimited text (.csv/.tsv) reader/writer.
 * Produces Excel-compatible workbooks with styled headers, proper numeric cells, and auto column widths
 * without requiring heavy third-party POI dependencies.
 */
object SpreadsheetEngine {

    private const val XLSX_MIME = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
    private val NUMERIC_LITERAL_REGEX = Regex("^-?(0|[1-9]\\d*)(\\.\\d+)?([eE][+-]?\\d+)?$")

    fun mimeTypeXlsx(): String = XLSX_MIME

    fun buildSessionReportWorkbook(records: List<CalculationRecord>): List<ExcelSheet> {
        val exportDate = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
        val summaryRows = buildList {
            add(listOf("Elemensys VoltLab Cal — Energy Storage Report"))
            add(listOf("Generated", exportDate, "Entries", records.size.toString()))
            add(emptyList())
            add(listOf("Index", "Time", "Calculator", "Mode / Cell System", "Result", "Unit", "Inputs", "Details"))
            records.forEachIndexed { idx, rec ->
                add(
                    listOf(
                        (idx + 1).toString(),
                        rec.formattedTime,
                        rec.type.title,
                        rec.modeLabel,
                        rec.primaryValue,
                        rec.primaryUnit,
                        rec.inputsSummary,
                        rec.detailsSummary,
                    )
                )
            }
        }
        return listOf(ExcelSheet(name = "Calculations", rows = summaryRows))
    }

    fun buildSingleRecordWorkbook(record: CalculationRecord): List<ExcelSheet> {
        val exportDate = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
        val summarySheet = ExcelSheet(
            name = "Summary",
            rows = listOf(
                listOf("Elemensys VoltLab Cal — Calculation Export"),
                listOf("Exported", exportDate),
                emptyList(),
                listOf("Field", "Value"),
                listOf("Calculator", record.type.title),
                listOf("Mode / Cell System", record.modeLabel),
                listOf("Primary Result", record.primaryValue),
                listOf("Unit", record.primaryUnit),
                listOf("Inputs", record.inputsSummary),
                listOf("Details", record.detailsSummary),
                listOf("Formula", record.type.formulaEquation),
                listOf("Notes", record.type.formulaNotes),
                listOf("Recorded At", record.formattedTime),
            ),
        )
        val tableSheet = ExcelSheet(
            name = "Data Table",
            rows = listOf(
                listOf("Index", "Time", "Calculator", "Mode / Cell System", "Result", "Unit", "Inputs", "Details"),
                listOf(
                    "1",
                    record.formattedTime,
                    record.type.title,
                    record.modeLabel,
                    record.primaryValue,
                    record.primaryUnit,
                    record.inputsSummary,
                    record.detailsSummary,
                ),
            ),
        )
        return listOf(summarySheet, tableSheet)
    }

    /** Writes a valid, styled OOXML .xlsx workbook to [outputStream]. */
    fun writeXlsx(sheets: List<ExcelSheet>, outputStream: OutputStream) {
        val safeSheets = if (sheets.isEmpty()) listOf(ExcelSheet("Sheet1", emptyList())) else sheets
        val sanitizedNames = makeUniqueSheetNames(safeSheets.map { it.name })

        ZipOutputStream(outputStream).use { zip ->
            fun putEntry(path: String, content: String) {
                zip.putNextEntry(ZipEntry(path))
                zip.write(content.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }

            putEntry("[Content_Types].xml", buildContentTypesXml(sanitizedNames.size))
            putEntry("_rels/.rels", buildRootRelsXml())
            putEntry("xl/workbook.xml", buildWorkbookXml(sanitizedNames))
            putEntry("xl/_rels/workbook.xml.rels", buildWorkbookRelsXml(sanitizedNames.size))
            putEntry("xl/styles.xml", buildStylesXml())

            safeSheets.forEachIndexed { idx, sheet ->
                putEntry("xl/worksheets/sheet${idx + 1}.xml", buildSheetXml(sheet.rows))
            }
        }
    }

    /** Reads either an OOXML .xlsx workbook (ZIP magic bytes PK) or delimited CSV/TSV text stream. */
    fun readSpreadsheet(inputStream: InputStream, fileName: String = "import.xlsx"): ParsedSpreadsheet {
        val bytes = inputStream.readBytes()
        if (bytes.isEmpty()) {
            return ParsedSpreadsheet(fileName = fileName, sheets = emptyList())
        }
        val isZip = bytes.size >= 4 &&
            bytes[0] == 0x50.toByte() &&
            bytes[1] == 0x4B.toByte()
        return if (isZip) {
            readXlsxBytes(bytes, fileName)
        } else {
            val text = bytes.toString(Charsets.UTF_8).removePrefix("\uFEFF")
            val rows = parseDelimitedText(text)
            ParsedSpreadsheet(fileName = fileName, sheets = listOf(ExcelSheet("Imported", rows)))
        }
    }

    private fun readXlsxBytes(bytes: ByteArray, fileName: String): ParsedSpreadsheet {
        val entries = mutableMapOf<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    entries[entry.name] = zip.readBytes()
                }
                entry = zip.nextEntry
            }
        }

        val sharedStrings = entries["xl/sharedStrings.xml"]?.let(::parseSharedStrings).orEmpty()
        val sheetNames = entries["xl/workbook.xml"]?.let(::parseWorkbookSheetNames).orEmpty()
        val sheetPaths = entries.keys
            .filter { it.matches(Regex("^xl/worksheets/sheet\\d+\\.xml$")) }
            .sortedBy { Regex("\\d+").find(it)?.value?.toIntOrNull() ?: Int.MAX_VALUE }

        if (sheetPaths.isEmpty()) {
            throw IllegalArgumentException("No worksheet found inside this Excel (.xlsx) file.")
        }

        val sheets = sheetPaths.mapIndexed { idx, path ->
            val rows = entries[path]?.let { parseWorksheetXml(it, sharedStrings) }.orEmpty()
            val name = sheetNames.getOrNull(idx) ?: "Sheet${idx + 1}"
            ExcelSheet(name = name, rows = rows)
        }
        return ParsedSpreadsheet(fileName = fileName, sheets = sheets)
    }

    private fun parseSharedStrings(xmlBytes: ByteArray): List<String> {
        val doc = newXmlBuilder().parse(ByteArrayInputStream(xmlBytes))
        val siNodes = doc.getElementsByTagName("si")
        val list = ArrayList<String>(siNodes.length)
        for (i in 0 until siNodes.length) {
            val si = siNodes.item(i) as? Element ?: continue
            val tNodes = si.getElementsByTagName("t")
            val sb = StringBuilder()
            for (j in 0 until tNodes.length) {
                sb.append(tNodes.item(j).textContent.orEmpty())
            }
            list.add(sb.toString())
        }
        return list
    }

    private fun parseWorkbookSheetNames(xmlBytes: ByteArray): List<String> {
        return runCatching {
            val doc = newXmlBuilder().parse(ByteArrayInputStream(xmlBytes))
            val sheetNodes = doc.getElementsByTagName("sheet")
            (0 until sheetNodes.length).mapNotNull { idx ->
                (sheetNodes.item(idx) as? Element)?.getAttribute("name")?.takeIf { it.isNotBlank() }
            }
        }.getOrDefault(emptyList())
    }

    private fun parseWorksheetXml(xmlBytes: ByteArray, sharedStrings: List<String>): List<List<String>> {
        val doc = newXmlBuilder().parse(ByteArrayInputStream(xmlBytes))
        val rowNodes = doc.getElementsByTagName("row")
        val result = ArrayList<List<String>>(rowNodes.length)

        for (i in 0 until rowNodes.length) {
            val rowEl = rowNodes.item(i) as? Element ?: continue
            val cellsMap = sortedMapOf<Int, String>()
            val children = rowEl.childNodes
            var nextImplicitCol = 0

            for (j in 0 until children.length) {
                val node = children.item(j)
                if (node.nodeType != Node.ELEMENT_NODE) continue
                val cellEl = node as Element
                if (cellEl.localName != "c" && cellEl.tagName != "c" && !cellEl.tagName.endsWith(":c")) continue

                val ref = cellEl.getAttribute("r")
                val colIdx = if (ref.isNotBlank()) columnIndexFromRef(ref) else nextImplicitCol
                nextImplicitCol = colIdx + 1

                val type = cellEl.getAttribute("t")
                val cellText = when (type) {
                    "s" -> {
                        val idx = firstChildText(cellEl, "v")?.trim()?.toIntOrNull()
                        if (idx != null && idx in sharedStrings.indices) sharedStrings[idx] else ""
                    }
                    "inlineStr" -> {
                        val tNodes = cellEl.getElementsByTagName("t")
                        val sb = StringBuilder()
                        for (k in 0 until tNodes.length) {
                            sb.append(tNodes.item(k).textContent.orEmpty())
                        }
                        sb.toString()
                    }
                    "b" -> if (firstChildText(cellEl, "v")?.trim() == "1") "TRUE" else "FALSE"
                    "str" -> firstChildText(cellEl, "v").orEmpty()
                    else -> firstChildText(cellEl, "v").orEmpty()
                }
                cellsMap[colIdx] = cellText.trim()
            }

            if (cellsMap.isNotEmpty()) {
                val maxCol = cellsMap.lastKey()
                val rowList = (0..maxCol).map { cellsMap[it].orEmpty() }
                if (rowList.any { it.isNotBlank() }) {
                    result.add(rowList)
                }
            }
        }
        return result
    }

    private fun firstChildText(parent: Element, localTag: String): String? {
        val list = parent.getElementsByTagName(localTag)
        if (list.length > 0) return list.item(0).textContent
        return null
    }

    private fun newXmlBuilder() = DocumentBuilderFactory.newInstance().apply {
        isNamespaceAware = false
        runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
        runCatching { setFeature("http://xml.org/sax/features/external-general-entities", false) }
        runCatching { setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
    }.newDocumentBuilder()

    /** Parses CSV, semicolon-delimited, or tab-delimited spreadsheet text. */
    fun parseDelimitedText(text: String): List<List<String>> {
        val lines = text.lineSequence().map { it.trimEnd('\r') }.filter { it.isNotBlank() }.toList()
        if (lines.isEmpty()) return emptyList()

        val sample = lines.first()
        val delimiter = when {
            sample.count { it == '\t' } >= 1 -> '\t'
            sample.count { it == ';' } > sample.count { it == ',' } -> ';'
            else -> ','
        }

        return lines.map { line -> splitCsvLine(line, delimiter) }
    }

    private fun splitCsvLine(line: String, delimiter: Char): List<String> {
        val out = mutableListOf<String>()
        val cur = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        cur.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == delimiter && !inQuotes -> {
                    out.add(cur.toString().trim())
                    cur.setLength(0)
                }
                else -> cur.append(ch)
            }
            i++
        }
        out.add(cur.toString().trim())
        return out
    }

    private fun buildContentTypesXml(sheetCount: Int): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""")
        append("""<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""")
        append("""<Default Extension="xml" ContentType="application/xml"/>""")
        append("""<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>""")
        append("""<Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>""")
        for (i in 1..sheetCount) {
            append("""<Override PartName="/xl/worksheets/sheet$i.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>""")
        }
        append("""</Types>""")
    }

    private fun buildRootRelsXml(): String =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
            """<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""" +
            """<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>""" +
            """</Relationships>"""

    private fun buildWorkbookXml(sheetNames: List<String>): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">""")
        append("""<sheets>""")
        sheetNames.forEachIndexed { idx, name ->
            append("""<sheet name="${escapeXml(name)}" sheetId="${idx + 1}" r:id="rId${idx + 1}"/>""")
        }
        append("""</sheets>""")
        append("""</workbook>""")
    }

    private fun buildWorkbookRelsXml(sheetCount: Int): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
        for (i in 1..sheetCount) {
            append("""<Relationship Id="rId$i" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet$i.xml"/>""")
        }
        append("""<Relationship Id="rId${sheetCount + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>""")
        append("""</Relationships>""")
    }

    /** Styles: 0=Body, 1=Teal Header, 2=Numeric, 3=Title Banner, 4=Zebra Row */
    private fun buildStylesXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <fonts count="3">
    <font><sz val="11"/><color rgb="FF101B22"/><name val="Calibri"/></font>
    <font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>
    <font><b/><sz val="14"/><color rgb="FF0A2E36"/><name val="Calibri"/></font>
  </fonts>
  <fills count="4">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FF0A7B83"/><bgColor indexed="64"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFF3F6F9"/><bgColor indexed="64"/></patternFill></fill>
  </fills>
  <borders count="2">
    <border><left/><right/><top/><bottom/><diagonal/></border>
    <border>
      <left style="thin"><color rgb="FFD6E0E8"/></left>
      <right style="thin"><color rgb="FFD6E0E8"/></right>
      <top style="thin"><color rgb="FFD6E0E8"/></top>
      <bottom style="thin"><color rgb="FFD6E0E8"/></bottom>
      <diagonal/>
    </border>
  </borders>
  <cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
  <cellXfs count="5">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0" applyBorder="1" applyAlignment="1"><alignment vertical="center" wrapText="1"/></xf>
    <xf numFmtId="0" fontId="1" fillId="2" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment vertical="center" horizontal="center"/></xf>
    <xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0" applyBorder="1" applyAlignment="1"><alignment vertical="center" horizontal="right"/></xf>
    <xf numFmtId="0" fontId="2" fillId="0" borderId="0" xfId="0" applyFont="1" applyAlignment="1"><alignment vertical="center"/></xf>
    <xf numFmtId="0" fontId="0" fillId="3" borderId="1" xfId="0" applyFill="1" applyBorder="1" applyAlignment="1"><alignment vertical="center" wrapText="1"/></xf>
  </cellXfs>
</styleSheet>"""

    private fun buildSheetXml(rows: List<List<String>>): String = buildString {
        val maxCols = max(1, rows.maxOfOrNull { it.size } ?: 1)
        val maxRows = max(1, rows.size)
        val endRef = "${columnName(maxCols - 1)}$maxRows"

        // Estimate column widths for crisp Excel layout
        val colWidths = IntArray(maxCols) { 12 }
        rows.forEach { row ->
            row.forEachIndexed { c, value ->
                val est = (value.length + 3).coerceIn(10, 44)
                if (est > colWidths[c]) colWidths[c] = est
            }
        }

        // Detect header row index (first row with >= 2 non-empty cells after any title/blank row)
        val headerRowIdx = rows.indexOfFirst { row ->
            row.size >= 4 && row.all { it.isNotBlank() }
        }.takeIf { it >= 0 } ?: rows.indexOfFirst { it.size >= 2 }.takeIf { it >= 0 && rows.size > 1 && rows[0].size == 1 } ?: -1

        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
        append("""<dimension ref="A1:$endRef"/>""")
        append("""<cols>""")
        for (c in 0 until maxCols) {
            append("""<col min="${c + 1}" max="${c + 1}" width="${colWidths[c]}" customWidth="1"/>""")
        }
        append("""</cols>""")
        append("""<sheetData>""")

        rows.forEachIndexed { rIdx, row ->
            val rNum = rIdx + 1
            val isTitle = rIdx == 0 && row.size == 1 && rows.size > 1
            val isHeader = rIdx == headerRowIdx
            val isZebra = headerRowIdx >= 0 && rIdx > headerRowIdx && (rIdx - headerRowIdx) % 2 == 0
            val heightAttr = when {
                isTitle -> """ ht="26" customHeight="1""""
                isHeader -> """ ht="22" customHeight="1""""
                else -> ""
            }
            append("""<row r="$rNum"$heightAttr>""")
            row.forEachIndexed { cIdx, raw ->
                val cellRef = "${columnName(cIdx)}$rNum"
                val trimmed = raw.trim()
                val isNumericValue = !isTitle && !isHeader &&
                    trimmed.toDoubleOrNull()?.isFinite() == true &&
                    NUMERIC_LITERAL_REGEX.matches(trimmed)
                val styleId = when {
                    isTitle -> 3
                    isHeader -> 1
                    isNumericValue -> 2
                    isZebra -> 4
                    else -> 0
                }
                if (isNumericValue) {
                    append("""<c r="$cellRef" s="$styleId"><v>$trimmed</v></c>""")
                } else {
                    append("""<c r="$cellRef" s="$styleId" t="inlineStr"><is><t xml:space="preserve">${escapeXml(raw)}</t></is></c>""")
                }
            }
            append("""</row>""")
        }

        append("""</sheetData>""")
        append("""</worksheet>""")
    }

    private fun makeUniqueSheetNames(names: List<String>): List<String> {
        val used = mutableSetOf<String>()
        return names.mapIndexed { idx, raw ->
            val base = raw.replace(Regex("[\\\\/?*\\[\\]:]"), " ").trim().take(28).ifBlank { "Sheet${idx + 1}" }
            var candidate = base
            var suffix = 2
            while (!used.add(candidate)) {
                candidate = "${base.take(25)} $suffix"
                suffix++
            }
            candidate
        }
    }

    fun columnName(index: Int): String {
        var n = index
        val sb = StringBuilder()
        while (n >= 0) {
            sb.append(('A' + (n % 26)))
            n = (n / 26) - 1
        }
        return sb.reverse().toString()
    }

    fun columnIndexFromRef(ref: String): Int {
        var col = 0
        for (ch in ref) {
            if (ch in 'A'..'Z') {
                col = col * 26 + (ch - 'A' + 1)
            } else if (ch in 'a'..'z') {
                col = col * 26 + (ch - 'a' + 1)
            } else {
                break
            }
        }
        return (col - 1).coerceAtLeast(0)
    }

    private fun escapeXml(input: String): String = buildString(input.length) {
        for (ch in input) {
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&apos;")
                '\t', '\n', '\r' -> append(ch)
                else -> if (ch.code >= 0x20) append(ch)
            }
        }
    }
}

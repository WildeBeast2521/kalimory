package io.github.gonbei774.calisthenicsmemory.viewmodel

/**
 * CSV helpers following RFC 4180 (pure functions, no Android).
 *
 * - export: quote only fields with a comma, quote or line break, or that start with # (a comment otherwise),
 *   and write inner quotes as "".
 * - import: split fields honouring quotes, including commas, line breaks
 *   and "" inside them.
 *
 * Parsing is lenient for older files:
 * a quote opens a field only at its start; a " inside a field is
 * an ordinary character, so unquoted CSV from older versions
 * (with " in comments, say) is still read correctly.
 */

/**
 * Escapes a field (RFC 4180; quoted only with special characters).
 */
fun csvEscape(field: String): String =
    if (field.startsWith('#') || field.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) {
        "\"" + field.replace("\"", "\"\"") + "\""
    } else {
        field
    }

/**
 * Joins fields into one CSV line, escaping each.
 */
fun csvRow(vararg fields: String): String = fields.joinToString(",") { csvEscape(it) }

/**
 * Splits CSV text into records (lists of fields),
 *
 * handling commas, line breaks and "" inside quotes. Records end at a line break
 * outside quotes (\n, \r\n or \r). Empty text gives an empty list.
 */
fun parseCsv(text: String, separator: Char = ','): List<List<String>> = readCsv(text, separator).map { it.fields }

/** One record: the line of the file it starts on (from 1), its fields, and whether it is a comment (its first field starts with an unquoted #). */
internal class CsvRecord(val line: Int, val fields: List<String>, val isComment: Boolean)

private fun readCsv(text: String, separator: Char): List<CsvRecord> {
    val records = mutableListOf<CsvRecord>()
    var line = 1
    var recordLine = 1
    var firstFieldQuoted = false
    var fields = mutableListOf<String>()
    val field = StringBuilder()
    var inQuotes = false
    // Whether the field began with a quote (a later " is then literal).
    var fieldStartedWithQuote = false
    var fieldIsEmpty = true  // Nothing collected yet: at the start of the field.

    var i = 0
    val n = text.length

    fun endField() {
        if (fields.isEmpty()) firstFieldQuoted = fieldStartedWithQuote
        fields.add(field.toString())
        field.setLength(0)
        inQuotes = false
        fieldStartedWithQuote = false
        fieldIsEmpty = true
    }

    fun endRecord() {
        endField()
        records.add(CsvRecord(recordLine, fields, isComment = !firstFieldQuoted && fields.first().startsWith("#")))
        fields = mutableListOf()
        recordLine = line
    }

    while (i < n) {
        val c = text[i]
        // A line ends at \n, or at a \r that no \n follows.
        if (c == '\n' || (c == '\r' && text.getOrNull(i + 1) != '\n')) line++

        if (inQuotes) {
            if (c == '"') {
                // "" is an escaped quote; otherwise the quoted part ends.
                if (i + 1 < n && text[i + 1] == '"') {
                    field.append('"')
                    i += 2
                    continue
                } else {
                    inQuotes = false
                    i++
                    continue
                }
            } else {
                field.append(c)
                i++
                continue
            }
        }

        when (c) {
            '"' -> {
                if (fieldIsEmpty) {
                    // Only a " at the start of a field opens quoting.
                    inQuotes = true
                    fieldStartedWithQuote = true
                    fieldIsEmpty = false
                } else {
                    // A " inside a field is literal (lenient).
                    field.append(c)
                }
                i++
            }
            separator -> {
                endField()
                i++
            }
            '\r' -> {
                // \r\n is one line break: the \n ends the record.
                if (text.getOrNull(i + 1) != '\n') endRecord()
                i++
            }
            '\n' -> {
                endRecord()
                i++
            }
            else -> {
                field.append(c)
                fieldIsEmpty = false
                i++
            }
        }
    }

    // The rest, when there is no final line break.
    if (field.isNotEmpty() || fields.isNotEmpty() || fieldStartedWithQuote) {
        endRecord()
    }

    return records
}

/**
 * Data records without comment (#) and blank lines,
 *
 * matching the old `lines().filter { it.isNotBlank() && !it.startsWith("#") }`.
 * In old CSV a record is a line, so nothing changes; in new CSV a quoted line break
 * stays inside one record.
 */
fun parseCsvRecords(text: String): List<List<String>> = parseCsvLines(text).map { it.fields }

/** [parseCsvRecords] with the line of the file each record starts on, for messages about it. */
internal fun parseCsvLines(text: String, separator: Char = ','): List<CsvRecord> =
    readCsv(text, separator).filter { record -> !record.isComment && record.fields.any { it.isNotBlank() } }

package com.aquacooling.partsync

import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class FoundPi(val origin: String, val name: String)

data class PiName(val name: String)

sealed class Reach {
    data class Open(val name: String) : Reach()
    data object Rejected : Reach()
    data object Down : Reach()
}

object Identity {
    fun read(body: String, marker: String?): PiName? {
        val app = jsonStringField(body, "app")
        val marked = marker == "1"
        if (app != "partsync" && !marked) return null
        if (app != null && app != "partsync") return null
        val name = jsonStringField(body, "name")?.trim().orEmpty().ifEmpty { "PartSync" }
        return PiName(name)
    }

    fun fetch(origin: String, connectMs: Int = 800, readMs: Int = 800): PiName? {
        return readApi(origin, connectMs, readMs) ?: readPage(origin, connectMs, readMs)
    }

    /** A typed address opens when that host answers with a page, even if the newer discovery route is missing. */
    fun confirm(origin: String, connectMs: Int, readMs: Int): Reach {
        val connection = open("$origin/", connectMs, readMs)
        return try {
            val code = connection.responseCode
            if (code !in 200..399) return Reach.Rejected
            val name = try {
                pageName(readSome(connection))?.name
            } catch (_: Exception) {
                null
            }
            Reach.Open(name ?: "PartSync")
        } catch (_: Exception) {
            Reach.Down
        } finally {
            release(connection)
        }
    }

    fun pageName(body: String): PiName? {
        if (!body.contains("PartSync")) return null
        return PiName("PartSync")
    }

    private fun readApi(origin: String, connectMs: Int, readMs: Int): PiName? {
        val connection = open("$origin/api/partsync", connectMs, readMs).apply {
            setRequestProperty("Accept", "application/json")
        }
        return try {
            if (connection.responseCode != 200) return null
            val marker = connection.getHeaderField("X-PartSync")
            read(readSome(connection), marker)
        } catch (_: Exception) {
            null
        } finally {
            release(connection)
        }
    }

    private fun readPage(origin: String, connectMs: Int, readMs: Int): PiName? {
        val connection = open("$origin/", connectMs, readMs)
        return try {
            if (connection.responseCode != 200) return null
            pageName(readSome(connection))
        } catch (_: Exception) {
            null
        } finally {
            release(connection)
        }
    }

    private fun open(url: String, connectMs: Int, readMs: Int): HttpURLConnection {
        return (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = connectMs
            readTimeout = readMs
            instanceFollowRedirects = false
            useCaches = false
            setRequestProperty("Connection", "close")
        }
    }

    private fun readSome(connection: HttpURLConnection): String {
        val output = ByteArrayOutputStream()
        connection.inputStream.use { input ->
            val buffer = ByteArray(4096)
            while (output.size() < 16384) {
                val read = input.read(buffer)
                if (read <= 0) break
                output.write(buffer, 0, minOf(read, 16384 - output.size()))
            }
        }
        return output.toString(Charsets.UTF_8.name())
    }

    private fun release(connection: HttpURLConnection) {
        try {
            connection.errorStream?.use { error ->
                val buffer = ByteArray(2048)
                while (error.read(buffer) > 0) {
                    // Drop the error body so the next request is not stuck on this connection.
                }
            }
        } catch (_: Exception) {
            // Already closed.
        } finally {
            connection.disconnect()
        }
    }

    fun jsonStringField(body: String, key: String): String? {
        val needle = "\"$key\""
        var from = 0
        while (from < body.length) {
            val at = body.indexOf(needle, from)
            if (at < 0) return null
            var index = at + needle.length
            while (index < body.length && body[index].isWhitespace()) index++
            if (index >= body.length || body[index] != ':') {
                from = at + needle.length
                continue
            }
            index++
            while (index < body.length && body[index].isWhitespace()) index++
            if (index >= body.length || body[index] != '"') return null
            index++
            val out = StringBuilder()
            while (index < body.length) {
                val char = body[index]
                if (char == '\\') {
                    if (index + 1 >= body.length) return null
                    when (val next = body[index + 1]) {
                        '"', '\\', '/' -> out.append(next)
                        'n' -> out.append('\n')
                        't' -> out.append('\t')
                        else -> out.append(next)
                    }
                    index += 2
                    continue
                }
                if (char == '"') return out.toString()
                out.append(char)
                index++
            }
            return null
        }
        return null
    }
}

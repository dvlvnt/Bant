package com.dvlvnt.bant.data

/** Bir program: sırayla hız bölümleri. Serbest yürüyüşte bölüm yok. */
data class Seg(val min: Int, val kmh: Double, val label: String)

data class Program(val id: String, val name: String, val about: String, val segs: List<Seg>) {
    val totalMin get() = segs.sumOf { it.min }
    fun segAt(sec: Int): Pair<Int, Seg>? {
        var t = 0
        segs.forEachIndexed { i, s -> t += s.min * 60; if (sec < t) return i to s }
        return null
    }
    fun segStart(i: Int) = segs.take(i).sumOf { it.min } * 60
}

object Programs {
    val free = Program("free", "Serbest yürüyüş", "Süre ve hız sende. Hedefe göre sesli takip.", emptyList())

    val all = listOf(
        free,
        Program("fat", "Yağ yakma", "30 dk · tempolu orta hız", listOf(
            Seg(5, 3.5, "Isınma"), Seg(20, 5.0, "Tempolu yürüyüş"), Seg(5, 3.5, "Soğuma"),
        )),
        Program("interval", "Aralıklı", "32 dk · hızlı ve yavaş dönüşümlü", buildList {
            add(Seg(5, 3.5, "Isınma"))
            repeat(6) { add(Seg(2, 6.0, "Hızlı")); add(Seg(2, 4.0, "Dinlen")) }
            add(Seg(3, 3.5, "Soğuma"))
        }),
        Program("long", "Uzun sakin", "45 dk · konuşabileceğin rahat hız", listOf(
            Seg(5, 3.5, "Isınma"), Seg(35, 4.3, "Sakin tempo"), Seg(5, 3.5, "Soğuma"),
        )),
        Program("desk", "Masa başı", "60 dk · çalışırken yavaş yürüyüş", listOf(
            Seg(60, 2.5, "Yavaş yürüyüş"),
        )),
    )

    fun byId(id: String) = all.firstOrNull { it.id == id } ?: free
}

package app.rydd.sync

data class Merge(
    val upsert: SyncContent,
    val delete: List<SyncDeleted>,
    // local tag uid to the uid it should have, when two phones made a tag with the same name
    val renameTags: Map<String, String>,
) {
    val isEmpty get() = upsert == SyncContent() && delete.isEmpty() && renameTags.isEmpty()
}

// newest version of each row wins, and a deletion beats anything older than it
fun merge(local: SyncContent, others: List<SyncContent>): Merge {
    val all = listOf(local) + others
    val deletedAt = HashMap<Pair<String, String>, Long>()
    for (d in all.flatMap { it.deleted }) {
        val key = d.kind to d.uid
        if (d.at > (deletedAt[key] ?: Long.MIN_VALUE)) deletedAt[key] = d.at
    }
    val delete = mutableListOf<SyncDeleted>()

    fun <T : SyncRow> pick(kind: String, rows: (SyncContent) -> List<T>): List<T> {
        val mine = rows(local).associateBy { it.uid }
        val best = HashMap<String, T>()
        for (row in all.flatMap(rows)) {
            val current = best[row.uid]
            if (current == null || newer(row, current)) best[row.uid] = row
        }
        val upsert = mutableListOf<T>()
        for ((uid, row) in best) {
            val gone = deletedAt[kind to uid]
            if (gone != null && gone >= row.updatedAt) {
                if (uid in mine) delete += SyncDeleted(kind, uid, gone)
            } else if (mine[uid] != row) {
                upsert += row
            }
        }
        return upsert
    }

    val tags = pick("tag") { it.tags }
    val aliases = tagAliases(local.tags.filter { tag -> delete.none { it.kind == "tag" && it.uid == tag.uid } }, tags)
    val renameTags = local.tags.mapNotNull { tag -> aliases[tag.uid]?.let { tag.uid to it } }.toMap()

    // links go to the kept tag
    fun SyncLink.kept() = copy(tag = aliases[tag] ?: tag)
    for ((key, at) in deletedAt.filterKeys { it.first == "link" }) {
        val (task, tag) = key.second.split("/", limit = 2).let { it[0] to it.getOrElse(1) { "" } }
        val kept = "link" to linkUid(task, aliases[tag] ?: tag)
        if (at > (deletedAt[kept] ?: Long.MIN_VALUE)) deletedAt[kept] = at
    }
    val links = pick("link") { content -> content.links.map { it.kept() } }
    val mine = local.links.map { it.kept() }.associateBy { it.uid }

    return Merge(
        upsert = SyncContent(
            areas = pick("area") { it.areas },
            projects = pick("project") { it.projects },
            headings = pick("heading") { it.headings },
            tasks = pick("task") { it.tasks },
            checklist = pick("checklist") { it.checklist },
            tags = tags.filter { it.uid !in aliases },
            links = links.filter { mine[it.uid] == null },
        ),
        delete = delete.distinct(),
        renameTags = renameTags,
    )
}

// same tie-break on every phone, or they'd pick different rows
private fun newer(a: SyncRow, b: SyncRow) =
    a.updatedAt > b.updatedAt || (a.updatedAt == b.updatedAt && a.toString() > b.toString())

// tag names are unique, so if two phones each made "Errand" everyone keeps the lower uid
private fun tagAliases(local: List<SyncTag>, incoming: List<SyncTag>): Map<String, String> {
    val byUid = local.associateBy { it.uid } + incoming.associateBy { it.uid }
    return byUid.values.groupBy { it.title.trim().lowercase() }.values
        .filter { it.size > 1 }
        .flatMap { same ->
            val keep = same.minOf { it.uid }
            same.filter { it.uid != keep }.map { it.uid to keep }
        }
        .toMap()
}

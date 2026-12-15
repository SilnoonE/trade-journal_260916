package example.showcase.v54

/**
 * v54.0 개선 과정에서 적용한 핵심 설계 패턴 (비공개 앱 구현과 분리된 일반화 예제)
 */

// ---------------------------------------------------------------------------
// 1. iText 7 다중 페이지 후처리(페이지 번호 스탬핑) 안전 패턴
// ---------------------------------------------------------------------------
/*
// BEFORE: immediateFlush = true(기본값) + flush() 후 flushed 페이지 수정 -> PdfException 발생
val document = Document(pdf, PageSize.A4)
// ... 여러 페이지 추가 ...
document.flush()
for (i in 1..pdf.numberOfPages) {
    val page = pdf.getPage(i)
    PdfCanvas(page.newContentStreamAfter(), page.resources, pdf) // 이미 flush된 페이지에서 실패
}
document.close()

// AFTER: immediateFlush = false로 페이지를 유지한 뒤 닫기 직전에 일괄 스탬핑
val document = Document(pdf, PageSize.A4, /* immediateFlush = */ false)
// ... 여러 페이지 추가 ...
for (i in 1..pdf.numberOfPages) {
    val page = pdf.getPage(i)
    if (page.isFlushed) continue
    runCatching {
        val canvas = PdfCanvas(page.newContentStreamAfter(), page.resources, pdf)
        // "Page 01 / 05" 형태로 중앙 하단 스탬핑
    }
}
document.close()
*/

// ---------------------------------------------------------------------------
// 2. Android SAF OutputStream 3단계 호환 폴백 패턴
// ---------------------------------------------------------------------------
/*
fun openOutputStreamSafely(resolver: ContentResolver, uri: Uri): OutputStream? {
    for (mode in listOf("wt", "w")) {
        runCatching { resolver.openOutputStream(uri, mode) }.getOrNull()?.let { return it }
    }
    return runCatching { resolver.openOutputStream(uri) }.getOrNull()
}
*/

// ---------------------------------------------------------------------------
// 3. 인앱 리뷰 피로도 방지 정책(순수 함수 분리로 JVM 단위 테스트 가능)
// ---------------------------------------------------------------------------
/*
fun shouldRequestInAppReview(
    recordCount: Int,
    firstUsedAtMs: Long,
    lastPromptedAtMs: Long,
    promptCount: Int,
    nowMs: Long,
    isPositiveMilestone: Boolean
): Boolean {
    if (recordCount <= 0) return false
    if (promptCount >= 3) return false
    if (lastPromptedAtMs > 0L && (nowMs - lastPromptedAtMs) < 30L * 24 * 60 * 60 * 1000L) {
        return false
    }
    if (isPositiveMilestone) return true
    val usedLongEnough = firstUsedAtMs > 0L && (nowMs - firstUsedAtMs) >= 2L * 24 * 60 * 60 * 1000L
    return recordCount >= 10 || (recordCount >= 5 && usedLongEnough)
}
*/

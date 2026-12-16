package example.showcase.v55

/**
 * v55.0 PDF 투자 리포트 PB 에디션 전면 개편에서 적용한 핵심 설계 패턴
 * (비공개 앱 구현과 분리된 일반화 개념 예제)
 */

// ---------------------------------------------------------------------------
// 1. Android Bitmap 없이 iText 7 순수 벡터 차트 생성 패턴 (확대 선명도 + OOM 방지)
// ---------------------------------------------------------------------------
/*
fun createVectorTrendChart(pdf: PdfDocument, font: PdfFont, points: List<Pair<Double, Double>>): Image {
    val xObj = PdfFormXObject(Rectangle(498f, 195f))
    val canvas = PdfCanvas(xObj, pdf)

    // 반투명 누적 영역 채우기
    val areaState = PdfExtGState().setFillOpacity(0.11f)
    canvas.saveState().setExtGState(areaState).setFillColor(DeviceRgb(30, 58, 138))
    // ... moveTo / lineTo / closePath().fill() ...
    canvas.restoreState()

    // 벡터 누적 라인 및 노드 렌더링
    canvas.saveState().setStrokeColor(DeviceRgb(30, 58, 138)).setLineWidth(2.0f)
    // ... polyline stroke ...
    canvas.restoreState()

    return Image(xObj).setAutoScale(true)
}
*/

// ---------------------------------------------------------------------------
// 2. 페이지 경계에서 표 행·메모가 찢어지지 않도록 보호하는 패턴
// ---------------------------------------------------------------------------
/*
fun addSafeRowCell(table: Table, text: String, font: PdfFont) {
    table.addCell(
        Cell()
            .setKeepTogether(true) // 행 단위 분리 방지: 한 글자 단위 찢어짐 차단
            .setBorder(Border.NO_BORDER)
            .setBorderBottom(SolidBorder(DeviceRgb(226, 232, 240), 0.6f))
            .setPadding(5.5f)
            .add(Paragraph(text).setFont(font).setFontSize(7.8f).setMargin(0f))
    )
}
*/

// ---------------------------------------------------------------------------
// 3. 앱 현재 언어별 시스템 폰트 라우팅 (라틴/베트남어 성조 + CJK 동시 대응)
// ---------------------------------------------------------------------------
/*
fun resolvePdfFontPath(langCode: String, bold: Boolean): List<String> {
    return if (langCode in setOf("en", "es", "vi")) {
        // 라틴·스페인어 악센트·베트남어 성조를 모두 지원하는 시스템 폰트 우선
        if (bold) listOf("/system/fonts/Roboto-Bold.ttf", "/system/fonts/NotoSans-Bold.ttf")
        else listOf("/system/fonts/Roboto-Regular.ttf", "/system/fonts/NotoSans-Regular.ttf")
    } else {
        // CJK(한국어·일본어·중국어) 정적 폰트 우선 (가변 폰트 -VF 제외)
        listOf("/system/fonts/NotoSansCJK-Regular.ttc,0", "/system/fonts/NotoSansKR-Regular.ttf")
    }
}
*/

// ---------------------------------------------------------------------------
// 4. 저장된 PDF SAF Uri 원클릭 공유 Intent 패턴
// ---------------------------------------------------------------------------
/*
fun shareSavedPdf(context: Context, pdfUri: Uri, chooserTitle: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, pdfUri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, chooserTitle))
}
*/

# 홍보영상을 웹사이트 안에서 재생하도록 개선
작성일: 2026-11-28 · 주식매매노트 / Y Labs

[실제 적용 화면](https://tradingnote.kr/#video) · [YouTube 원본](https://youtube.com/shorts/mveOZO26DSE)

## 왜 추가했나

주식매매노트의 사용 흐름을 짧게 보여주는 홍보영상을 만들었습니다. 홈페이지를 찾은 사람이 앱 설명과 화면 이미지를 살펴보면서 영상도 바로 볼 수 있도록, 기존 페이지에 소개 영상 영역을 추가했습니다. AI 코딩 도구의 도움을 받아 구현하고, 배포 후 실제 사이트에서 재생 버튼을 눌러 동작을 확인했습니다.

## 변경 전과 후

| 항목 | 변경 전 | 변경 후 |
|---|---|---|
| 홈페이지 소개 | 설명 문구와 앱 화면 이미지 중심 | 설명·이미지와 함께 홍보영상 제공 |
| 영상 접근 | 홈페이지 내 재생 영역 없음 | 페이지 안에서 YouTube 영상 재생 |
| 배치 | 소개·백업 분석 영역 다음에 핵심 기능 소개 | 핵심 기능 소개 앞에 영상 영역 추가 |
| 화면 구성 | 영상 전용 레이아웃 없음 | 넓은 화면에서는 설명과 영상 나란히 배치, 700px 이하에서는 세로 배치 |
| 재생 방식 | 해당 없음 | 방문자가 눌러 재생, 자동재생 요청 없음 |
| 외부 이동 | 영상 전용 링크 없음 | YouTube에서 직접 볼 수 있는 링크도 제공 |

페이지 흐름은 다음과 같이 바뀌었습니다.

```text
변경 전: 앱 소개·백업 분석 → 핵심 기능 → 앱 화면 → 업데이트
변경 후: 앱 소개·백업 분석 → 소개 영상 → 핵심 기능 → 앱 화면 → 업데이트
```

## 어떤 코드를 바꿨나

운영 소스의 `dist/index.html` 한 파일에 영상 섹션과 전용 CSS를 추가했습니다. 기존 분석 JavaScript나 Android 앱 코드는 수정하지 않았습니다. 아래는 실제 변경에서 발췌한 화면 코드이며, 운영 소스 전체를 공개하는 것은 아닙니다.

### 1. 영상 영역 추가

변경 전에는 영상용 섹션 없이 핵심 기능 섹션으로 이어졌습니다. 변경 후에는 다음 구조를 그 앞에 삽입했습니다. 설명 문구 부분만 축약했습니다.

```html
<section class="promo-video section" id="video"
         aria-labelledby="promo-video-title">
  <div class="wrap promo-video-grid">
    <div>
      <span class="kicker">주식매매노트 소개 영상</span>
      <h2 id="promo-video-title">
        나의 투자 기록,<br>영상으로 만나보세요.
      </h2>
      <!-- 소개 문구 -->
      <a class="promo-video-link"
         href="https://youtube.com/shorts/mveOZO26DSE"
         target="_blank" rel="noopener noreferrer">
        YouTube에서 영상 보기
      </a>
    </div>
    <div class="promo-video-frame">
      <iframe
        src="https://www.youtube-nocookie.com/embed/mveOZO26DSE?playsinline=1&amp;rel=0"
        title="주식매매노트 홍보영상"
        width="360" height="640" loading="lazy"
        referrerpolicy="strict-origin-when-cross-origin"
        allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture; web-share"
        allowfullscreen>
      </iframe>
    </div>
  </div>
</section>
```

Shorts 주소를 단순 링크로만 넣지 않고 YouTube 임베드 주소로 연결했습니다. `playsinline=1`을 사용해 지원되는 모바일 환경에서 페이지 안의 재생을 요청합니다. `allow`의 autoplay 권한은 자동재생을 실행하는 설정이 아니며, 주소에 `autoplay=1`을 넣지 않았습니다.

`loading="lazy"`로 브라우저의 지연 로딩을 활용하고, iframe에 제목을 넣었습니다. `youtube-nocookie.com`을 사용했지만 외부 영상 서비스와의 통신이 없는 구조는 아닙니다. `rel=0` 또한 관련 영상을 완전히 없애는 설정으로 설명하지 않습니다.

### 2. 기존 사이트 색상에 맞춘 반응형 스타일

아래는 추가한 CSS 중 레이아웃과 영상 비율을 결정하는 부분입니다.

```css
.promo-video {
  background: #eef5ff;
  scroll-margin-top: 90px;
}
.promo-video-grid {
  display: grid;
  grid-template-columns: 1fr minmax(260px, 340px);
  gap: 64px;
  align-items: center;
  max-width: 960px;
}
.promo-video-frame {
  width: 100%;
  aspect-ratio: 9/16;
  border-radius: 24px;
  overflow: hidden;
  background: var(--navy);
  box-shadow: var(--shadow);
}
.promo-video-frame iframe {
  display: block;
  width: 100%;
  height: 100%;
  border: 0;
}
@media (max-width: 700px) {
  .promo-video-grid { grid-template-columns: 1fr; gap: 28px; }
  .promo-video-frame { max-width: 340px; margin: auto; }
}
@media print {
  .promo-video { display: none; }
}
```

사이트의 연한 푸른 배경과 기존 네이비·그림자 변수를 사용했습니다. 세로 영상은 9:16 비율로 유지하고, 화면이 좁아지면 설명 아래에 배치하도록 했습니다. 인쇄할 때는 재생할 수 없는 영상 영역을 숨기도록 했습니다.

## 직접 확인한 결과와 범위

- 배포가 성공한 뒤 공식 도메인 `tradingnote.kr/#video`에서 새 섹션과 플레이어가 표시되는 것을 확인했습니다.
- 재생 버튼을 누른 뒤 실제 영상 화면과 재생 시간이 진행되는 것을 확인했습니다. 확인 당시 플레이어는 전체 길이 59초 중 1초 지점을 표시했습니다.
- 넓은 화면에서 설명과 세로형 영상이 나란히 배치되는 것을 화면으로 확인했습니다.
- 소스 변경 내역은 HTML 한 파일에 섹션·스타일을 추가한 범위입니다.
- 모바일 대응 CSS는 추가했지만, 이번 기록에서 실제 휴대전화별 재생·전체 화면 전환까지 검증했다고 주장하지 않습니다.
- 기존 백업 분석 기능 전체에 대한 회귀 테스트를 수행한 작업은 아닙니다.

## 이번 작업의 의미

홈페이지를 처음 방문한 사람이 글과 정적인 화면만으로 이해하기 어려운 앱의 분위기와 사용 흐름을 영상으로 확인할 수 있게 했습니다. 영상 추가가 설치 전환율을 높였는지는 아직 측정하지 않았습니다. 배포와 재생 확인까지를 이번 결과로 기록하고, 실제 방문자의 반응은 이후 운영 지표로 살펴보려 합니다.

앱 핵심 계산 로직, 개인 거래·백업 데이터, 인증 정보와 운영 배포 설정은 이 문서에 포함하지 않았습니다.


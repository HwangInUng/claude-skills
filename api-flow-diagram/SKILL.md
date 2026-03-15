---
name: api-flow-diagram
description: >
  API 엔드포인트 또는 클래스.메서드 정보를 입력받아 코드베이스를 실제로 탐색하고, 실행 흐름을 Mermaid 다이어그램으로 시각화한 후 PNG/SVG 이미지로 저장하는 스킬.
  팀 코드 리뷰, 기술 문서화, 온보딩 자료 제작에 활용한다.
  사용자가 다음과 같은 상황에서 언급하면 반드시 이 스킬을 사용해야 한다:
  - "이 API 흐름을 다이어그램으로 그려줘", "시퀀스 다이어그램 만들어줘"
  - "POST /api/users 흐름 보여줘", "UserService.createUser 추적해줘"
  - "이 함수가 어떻게 동작하는지 그림으로 보고 싶어"
  - "코드 리뷰용 다이어그램 필요해", "온보딩 문서에 플로우 넣고 싶어"
  - "멀티모듈 흐름이 어떻게 연결되는지 보여줘"
---

# API Flow Diagram 스킬

API 엔드포인트나 메서드 하나를 받아 **코드베이스를 직접 읽고** 실행 순서를 정확하게 추적해 다이어그램 이미지로 저장한다.

---

## Step 0: 입력 파악

| 유형 | 예시 |
|------|------|
| REST 엔드포인트 | `POST /api/users/register`, `GET /orders/{id}` |
| 메서드 | `UserService.createUser`, `com.example.OrderService.placeOrder` |

입력이 명확하지 않으면 짧게 확인한다.

---

## Step 1: 코드베이스 탐색 — 진입점 찾기

### ⚠️ 핵심 원칙: 추측으로 그리지 않는다

다이어그램은 반드시 실제 소스 파일을 읽은 결과여야 한다. 파일을 읽지 않고 그린 다이어그램은 온보딩·코드 리뷰 용도로 신뢰할 수 없다.

**진입점 탐색 순서:**
1. 프로젝트 루트에서 멀티모듈 구조 파악 (`build.gradle`, `pom.xml`, `package.json`)
2. Grep으로 진입점 검색
3. 파일을 `Read`로 열어 메서드 구현 확인
4. **못 찾으면 멈춘다** — 사용자에게 파일 경로를 물어본다

**프레임워크별 검색 패턴:**

| 프레임워크 | Grep 패턴 | 레이어 |
|-----------|-----------|--------|
| Spring Boot | `@PostMapping.*path` 또는 `@RequestMapping` | Controller → Service → Repository |
| FastAPI/Flask | `@app.post\|@router.get\|path\(` | Router → Service → ORM |
| Express/NestJS | `router.post\|@Post\(\|@Controller\(` | Controller → Service → Repository |

---

## Step 2: 호출 체인 추적

depth-first로 추적하며 아래 항목을 기록한다.

| 항목 | 예시 |
|------|------|
| 모듈 소속 | `user-api`, `user-domain` |
| 동기/비동기 | `@Async`, `Kafka publish`, `async/await` |
| 외부 시스템 | DB query, Redis, S3, 메시지 큐 |
| 예외 발생 지점 | `orElseThrow(...)`, `throw XxxException` |

**탐색 깊이 4~5단계.** 그 이상은 `...`로 생략하고 별도 다이어그램 제안.

**멀티모듈:** `import` 경로·패키지명으로 모듈 소속 판단, 모듈 경계를 넘는 호출은 반드시 시각적으로 구분.

---

## Step 3: 다이어그램 유형 선택

| 상황 | 선택 |
|------|------|
| REST API, 여러 서비스·레이어 통과 | **Sequence Diagram** (기본) |
| 단일 함수 내 조건 분기·루프가 복잡 | **Flowchart** |
| 클래스 간 의존 관계 | **Class Diagram** |

---

## Step 4: Mermaid 작성 — 시각화 규칙

### [Sequence Diagram]

**기본 구조 — 모듈은 `box`로 그루핑:**
```
sequenceDiagram
    autonumber
    actor Client
    box user-api 모듈
        participant UC as UserController
        participant US as UserService
    end
    box user-domain 모듈
        participant UR as UserRepository
    end
    participant DB as PostgreSQL
```

**① 생명주기(Activation)** — `activate`/`deactivate`로 처리 구간 표시:
```
activate UC
  UC->>US: registerUser(request)
  activate US
    US->>UR: existsByEmail(email)
    activate UR
    UR-->>US: boolean
    deactivate UR
  deactivate US
UC-->>Client: 200 OK
deactivate UC
```

**② 핵심 분기 타이틀** — `Note over`로 전체 참여자 스팬:
```
Note over Client, Kafka: 📋 이메일 중복 검증 로직
alt ❌ 이메일 중복
    ...
else ✅ 정상 처리
    ...
end
```

**③ 예외 응답** — `alt` 안에서는 `Note over` + ❌ 이모지로 강조:
```
alt ❌ 이메일 중복
    Note over Client, Kafka: ❌ DuplicateEmailException 발생 — 트랜잭션 롤백
    US-->>UC: throw DuplicateEmailException
    UC-->>Client: ❌ 409 Conflict
else ✅ 신규 이메일
    ...
end
```

**④ 비동기 처리** — `par` 블록으로 병렬성 명시:
```
par 비동기 처리 (@Async / Kafka)
    US-)EVS: sendVerificationEmail(userId, email)
    EVS-)Kafka: publish(user.email.verification)
and
    US-->>UC: RegisterResponse
end
```

#### ⚠️ Mermaid 문법 주의사항 (반드시 준수)

**1. `rect` 중첩 금지**
- `rect`는 최상위 레벨에만 — `alt`/`else`/`opt`/`loop`/`par` 안에 중첩하면 syntax error

**2. `activate`/`deactivate`는 `alt`/`else`와 교차 금지**
- `alt/else` 양쪽 브랜치에 동일 참여자의 `deactivate X`가 있으면 "Trying to inactivate an inactive participant" 오류
- **규칙**: `alt` 이전에 activate된 참여자는 `alt...end` 바깥에서 deactivate
- `alt/else` 안에서는 해당 브랜치 안에서 activate+deactivate가 완결되는 참여자만 허용

```
%% ✅ 올바른 패턴
activate US
US->>Redis: GET user:{id}
activate Redis
Redis-->>US: result
deactivate Redis       %% ← alt 전에 deactivate

alt ✅ 캐시 히트
    US-->>UC: RegisterResponse
else ❌ 캐시 미스
    US->>UR: findById(id)
    activate UR        %% ← 이 브랜치 안에서 완결
    UR-->>US: Optional[User]
    deactivate UR
end
deactivate US          %% ← alt/else 끝난 후
```

**3. 꺾쇠괄호 금지** — `Optional<User>` → `Optional[User]`

**4. 콜론 포함 레이블** — 큰따옴표로 감싸기: `A->>B: "key: value"`

---

### [Flowchart]

**① 예외 노드 — 빨간 스타일:**
```
style ErrorNode fill:#fee2e2,color:#991b1b,stroke:#f87171
```

**② 핵심 분기 — `subgraph` 타이틀 박스:**
```
subgraph 이메일 중복 검증
    CheckDuplicate{existsByEmail?}
    CheckDuplicate -- true --> ErrorDuplicate[❌ DuplicateEmailException]
    CheckDuplicate -- false --> NextStep
end
```

**③ 주의사항 메모 — 노란 점선 박스:**
```
NoteTransaction["⚠️ @Transactional\n예외 발생 시 전체 롤백"]
style NoteTransaction fill:#fef9c3,stroke:#eab308,stroke-dasharray:5 5,color:#713f12
SaveUser -.- NoteTransaction
```

**④ 비동기 노드 — 파란 배경:**
```
style AsyncNode fill:#dbeafe,stroke:#3b82f6,color:#1e40af
```

**⑤ 성공 종료 — 초록 배경:**
```
style EndSuccess fill:#dcfce7,color:#166534,stroke:#22c55e
```

---

## Step 5: 이미지 렌더링

1. `which mmdc` 확인 → 있으면: `mmdc -i <input.mmd> -o <output.png> -b white --width 1600`
2. 없으면: `npx @mermaid-js/mermaid-cli -i <input.mmd> -o <output.png> -b white --width 1600`
3. 모두 없으면: `.mmd` 파일만 저장 후 안내

```
⚠️ mmdc 미설치: npm install -g @mermaid-js/mermaid-cli
또는 https://mermaid.live 에서 .mmd 내용 붙여넣기
```

**파일명:** `POST /api/users/register` → `POST_api_users_register_flow.png`

**저장 위치:**
- 사용자 지정 경로가 있으면 그 경로에 저장
- 없으면 `~/Downloads/` — 프로젝트 루트 저장 시 버전 관리에 의도치 않게 포함될 수 있음

---

## Step 6: 결과 전달

이미지 경로를 알려주고 핵심 흐름을 3~5줄로 요약한다. Mermaid 원문도 코드 블록으로 함께 제공한다.

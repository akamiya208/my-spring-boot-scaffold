# AGENTS.md

このドキュメントは、`my-spring-boot-scaffold` プロジェクトにおけるアーキテクチャ設計規約・ディレクトリ構成・実装ルールを定義します。AIコーディングエージェントおよび開発者は、コードの追加・変更を行う際に必ず本規約に従ってください。

---

## 1. 技術スタック・前提環境

- **言語 / ランタイム**: Java 25
- **フレームワーク**: Spring Boot
- **テストフレームワーク**: Spock Framework (Groovy)
- **静的解析 / フォーマッタ**: Spotless (`googleJavaFormat`, `greclipse`), Checkstyle, SpotBugs, CodeNarc
- **ベースパッケージ**: `io.github.akamiya208.app`

---

## 2. アーキテクチャ方針（オニオンアーキテクチャ）

本プロジェクトでは **オニオンアーキテクチャ（Onion Architecture）** を採用します。

### 依存関係の原則

```text
[ api ] ───> [ domain (service / repository / model) ] <─── [ infra ]
```

- **依存の方向は常に外側から内側（`domain`）へ向かうこと。**
- `domain` 層はビジネスロジックとドメイン知識の中心であり、`api` 層や `infra` 層のクラス（DTO、Controller、RepositoryImpl、外部ライブラリ固有の永続化エンティティ等）を**絶対に import してはならない**。
- `infra` 層は `domain/repository` に定義されたインターフェースを実装することで、依存性逆転の原則（DIP）を実現する。

---

## 3. ディレクトリ（パッケージ）構成

`src/main/java/io/github/akamiya208/app/` 配下のパッケージ構成は以下の通りとします。

```text
src/main/java/io/github/akamiya208/app/
├── Application.java
├── api/
│   ├── ApiExceptionHandler.java          # グローバル例外ハンドラ (ResponseEntityExceptionHandler継承)
│   └── users/                            # リソース単位のパッケージ (例: users)
│       ├── dto/
│       │   ├── xxxRequest.java           # API リクエスト DTO
│       │   └── xxxResponse.java          # API レスポンス DTO
│       ├── xxxController.java            # Controller インターフェース (OpenAPI・ルーティング定義)
│       └── xxxControllerImpl.java        # Controller 実装クラス (@RestController)
├── domain/
│   ├── model/
│   │   └── ...                           # ドメインモデル (Entity / Value Object 等)
│   ├── service/
│   │   ├── dto/
│   │   │   └── xxxParams.java            # Service 入力用パラメータ DTO
│   │   └── YYYService.java               # ドメインサービス (@Service 具象クラス)
│   └── repository/
│       ├── dto/
│       │   └── ...                       # Repository 引数用 DTO
│       └── xxxRepository.java            # Repository インターフェース (※必ず interface にすること)
└── infra/
    └── xxxRepositoryImpl.java            # Repository 実装クラス (@Repository)
```

---

## 4. 各レイヤーの責務とデータ変換フロー

### データ変換の全体フロー

1. **`api/users` (Request 受信)**:
   `xxxControllerImpl` が `api/users/dto/xxxRequest` を受け取り、`domain/service/dto/xxxParams` に変換して `domain/service/YYYService` を呼び出す。
2. **`domain/service` (ビジネスロジック実行)**:
   `YYYService` がビジネスロジックを実行し、永続化や外部データ取得が必要な場合は `domain/repository/dto/**` に詰め直して `domain/repository/xxxRepository`（interface）を呼び出す。
3. **`infra` (データアクセス・外部連携)**:
   `infra/xxxRepositoryImpl` が DB アクセスや外部通信を実行し、取得結果を `domain/model/**` に変換して返す。
4. **`api/users` (Response 返却)**:
   `YYYService` から返却された `domain/model/**` を `xxxControllerImpl` が受け取り、`api/users/dto/xxxResponse` に詰め直して返却する。

---

### 4.1 `api` レイヤー

外部公開する REST API のエンドポイント定義、リクエスト/レスポンスの型変換、および例外ハンドリングを担います。

- **`api/ApiExceptionHandler.java`**
  - `@RestControllerAdvice` を付与し、Spring の `ResponseEntityExceptionHandler` を継承する。
  - 内部例外を `@ExceptionHandler` で検知したら、Spring 標準方式（第2引数 `body` に `null` を指定）で `super.handleExceptionInternal(ex, null, HttpHeaders.EMPTY, status, request)` に委譲する。独自エラーレスポンス DTO は作成しない。
- **`api/users/dto/xxxRequest.java`, `xxxResponse.java`**
  - エンドポイントごとのリクエスト・レスポンスを表す DTO（原則として Java `record` を推奨）。
  - Bean Validation アノテーション（`@NotNull`, `@NotBlank` 等）や OpenAPI の `@Schema` アノテーションはここに付与する。
- **`api/users/xxxController.java`（インターフェース）**
  - **必ず `interface` として定義する。**
  - OpenAPI アノテーション（`@Tag`, `@Operation`, `@ApiResponses` 等）、Spring MVC のマッピングアノテーション（`@RequestMapping`, `@GetMapping`, `@PostMapping` 等）、および `@Valid` / `@RequestBody` 等を定義し、実装コードからドキュメント定義を分離する。
- **`api/users/xxxControllerImpl.java`（実装クラス）**
  - `@RestController` を付与し、`xxxController` を `implements` する。
  - ビジネスロジックは記述せず、以下の処理のみを行う：
    1. `xxxRequest` から `domain/service/dto/xxxParams` への変換
    2. `domain/service/YYYService` の呼び出し
    3. `YYYService` から返された `domain/model/**` から `xxxResponse` への変換

### 4.2 `domain` レイヤー

アプリケーションのコアとなるドメインモデル、ビジネスロジック、およびリポジトリの抽象（インターフェース）を担います。

- **`domain/model/**`**
  - ドメインモデル（Entity / Value Object 等）を配置する。
  - `xxxRepository` の返り値、および `YYYService` から `xxxControllerImpl` への返り値として使用する。
- **`domain/service/dto/xxxParams.java`**
  - Controller から Service へ処理依頼を渡すためのパラメータ DTO（原則として Java `record` を推奨）。
- **`domain/service/YYYService.java`**
  - `@Service` アノテーションを付与した**具象クラス**として実装する（Service はインターフェース分離を行わない）。
  - `xxxParams` を受け取ってドメインロジックを実行し、`xxxRepository` を呼ぶ際は `domain/repository/dto/**` に詰め直して渡す。
  - 戻り値は `domain/model/**`（または `List<domain/model/**>` 等）を返す。
- **`domain/repository/dto/**`**
  - `YYYService` から `xxxRepository` へ渡すための引数用 DTO（検索条件や保存パラメータ等）。
- **`domain/repository/xxxRepository.java`**
  - **必ず `interface` として定義する。**
  - 引数は `domain/repository/dto/**` を受け取り、返り値は `domain/model/**`（または `Optional<domain/model/**>`, `List<domain/model/**>`）を返す。

### 4.3 `infra` レイヤー

DB アクセスや外部 API 通信など、技術的な詳細実装を担います。

- **`infra/xxxRepositoryImpl.java`**
  - `@Repository` アノテーションを付与し、`domain/repository/xxxRepository` インターフェースを `implements` する。
  - `domain/repository/dto/**` を受け取ってデータ操作を行い、結果を `domain/model/**` に変換して返却する。

---

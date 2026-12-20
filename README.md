# my-spring-boot-scaffold

Spring Boot アプリケーション。

## 必要環境

- Java 25
- [mise](https://mise.jdx.dev/)（任意: バージョン管理に利用する場合。`mise install` で `mise.toml` に定義された Java 25 を導入できます）

## アプリケーションの起動

開発サーバーの起動（Spring Boot DevTools 有効）:

```bash
./gradlew bootRun
```

実行可能 JAR のビルドと起動:

```bash
./gradlew bootJar
java -jar build/libs/my-spring-boot-scaffold-0.0.1-SNAPSHOT.jar
```

起動後の主なエンドポイント:

- OpenAPI / Swagger UI: `http://localhost:8080/swagger-ui.html`
- Actuator Health: `http://localhost:8080/actuator/health`

## テスト・カバレッジ

テスト実行（完了後に JaCoCo カバレッジレポートが自動生成されます）:

```bash
./gradlew test
```

- テストレポート: `build/reports/tests/test/index.html`
- JaCoCo カバレッジレポート: `build/reports/jacoco/test/html/index.html`

## Linter / Formatter

### Formatter (Spotless)

```bash
# フォーマットの自動適用
./gradlew spotlessApply

# フォーマットのチェックのみ
./gradlew spotlessCheck
```

### Linter / 静的解析

各ツールを個別に実行する場合:

```bash
# Checkstyle (Java 静的解析、設定: config/checkstyle/)
./gradlew checkstyleMain

# SpotBugs (Java バグ検出、レポート: build/reports/spotbugs/main.html)
./gradlew spotbugsMain

# CodeNarc (Groovy テスト静的解析、設定: config/codenarc/codenarc.xml)
./gradlew codenarcTest
```

### 一括チェック

テストおよびすべての Linter / Formatter チェックを一括実行します:

```bash
./gradlew check
```

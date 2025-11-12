# 🏦 Bank REST API

Приложение для управления банковскими картами на Spring Boot с поддержкой аутентификации JWT, ролевого доступа и безопасного хранения данных карт.

## 📋 Требования

- Java 17+
- Maven 3.8+
- PostgreSQL 14+ (или используйте Docker)
- Docker & Docker Compose (опционально, для dev-среды)

## 🚀 Быстрый старт

### Вариант 1: Docker Compose (рекомендуется)

```bash
# Клонируйте репозиторий
git clone <repo-url>
cd test-task-bank-rest

# Запустите с помощью Docker Compose
docker-compose up -d

# Приложение будет доступно на http://localhost:8080
# Swagger UI: http://localhost:8080/swagger-ui/index.html
```

### Вариант 2: Локальный запуск

#### Предусловия
- PostgreSQL запущена на `localhost:5432`
- Создана БД `bank_db` с пользователем `postgres`/пароль `1234`

#### Шаги
```bash
# Установите переменные окружения (опционально)
export JWT_SECRET=your-super-secret-jwt-key-for-production
export CARD_ENCRYPTION_KEY=1234567890123456

# Соберите проект
./mvnw clean package -DskipTests

# Запустите приложение
./mvnw spring-boot:run
```

## 🔐 Переменные окружения

| Переменная | Описание | Значение по умолчанию |
|-----------|---------|----------------------|
| `JWT_SECRET` | Секрет для подписания JWT токенов | `MySuperSecretKeyForJwtGenerationMustBeLongEnough12345` |
| `CARD_ENCRYPTION_KEY` | Ключ для шифрования номера карты (16+ символов) | `1234567890123456` |
| `SPRING_DATASOURCE_URL` | URL подключения к БД | `jdbc:postgresql://localhost:5432/bank_db` |
| `SPRING_DATASOURCE_USERNAME` | Пользователь БД | `postgres` |
| `SPRING_DATASOURCE_PASSWORD` | Пароль БД | `1234` |

> ⚠️ **Для продакшна**: установите все секреты в переменные окружения или используйте защищённое хранилище (Vault, Azure Key Vault).

## 📚 API Документация

### Swagger UI
```
http://localhost:8080/swagger-ui/index.html
```

### OpenAPI JSON
```
http://localhost:8080/v3/api-docs
```

## 🔑 Аутентификация

API использует JWT токены. Все эндпойнты (кроме `/api/auth/**`) требуют заголовка `Authorization`:

```bash
Authorization: Bearer <jwt-token>
```

### Получить токен

```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "email": "admin@example.com",
    "password": "admin123"
  }'
```

Ответ:
```json
{
  "jwt": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."
}
```

## 🎯 Основные функции

### Администратор
- ✅ Создание, блокировка, активация, удаление карт
- ✅ Управление пользователями и их ролями
- ✅ Просмотр всех карт системы

### Пользователь
- ✅ Просмотр своих карт (с пагинацией и фильтрацией)
- ✅ Просмотр баланса карты
- ✅ Запрос на блокировку своей карты
- ✅ Переводы между своими картами

## 🔐 Безопасность

- **Шифрование номера карты**: номера хранятся зашифрованными в БД с использованием AES-128/CBC с IV.
- **JWT аутентификация**: токены с подписью HS256, срок действия 24 часа.
- **Маскирование**: номера карт отображаются маскированными клиенту (`**** **** **** 1234`).
- **Ролевой доступ**: `@PreAuthorize` контроль на уровне методов контроллера.
- **Атомарные транзакции**: переводы между картами защищены блокировкой базы данных (PESSIMISTIC_WRITE).

## 🧪 Тестирование

```bash
# Запустить все тесты
./mvnw test

# Запустить конкретный тест
./mvnw test -Dtest=CardServiceTest

# С отчётом покрытия
./mvnw clean test jacoco:report
```

## 📦 Структура проекта

```
src/
├── main/
│   ├── java/com/example/bankrest/
│   │   ├── config/          # Spring конфигурация (Security, OpenAPI)
│   │   ├── controller/      # REST контроллеры
│   │   ├── service/         # Бизнес-логика
│   │   ├── repository/      # JPA репозитории
│   │   ├── entity/          # JPA сущности
│   │   ├── dto/             # Data Transfer Objects
│   │   ├── exception/       # Кастомные исключения и обработчик
│   │   ├── security/        # JWT, шифрование, фильтры
│   │   ├── mapper/          # Entity <-> DTO маппинг
│   │   └── util/            # Утилиты (маскирование)
│   └── resources/
│       ├── application.yml  # Конфигурация приложения
│       └── db/migration/    # Liquibase миграции
└── test/
    └── java/com/example/bankrest/
        └── service/         # Unit тесты сервисов
```

## 🛠️ Разработка

### Инструменты
- **Framework**: Spring Boot 3.5.7
- **ORM**: Hibernate + Spring Data JPA
- **DB Migrations**: Liquibase
- **Security**: Spring Security + JWT (jjwt)
- **API Docs**: Springdoc OpenAPI (Swagger)
- **Testing**: JUnit 5, Mockito
- **Database**: PostgreSQL 16

### Добавить новую миграцию БД

```bash
# Создайте новый файл в src/main/resources/db/migration/
# Например: 004-add-transaction-history.yaml

cat > src/main/resources/db/migration/004-add-transaction-history.yaml <<EOF
databaseChangeLog:
  - changeSet:
      id: 4
      author: your-name
      changes:
        - createTable:
            tableName: transactions
            columns:
              - column:
                  name: id
                  type: BIGSERIAL
                  constraints:
                    primaryKey: true
              # ... остальные колонки
EOF
```

Liquibase автоматически применит миграцию при старте приложения.

## 🐳 Docker

### Сборка образа приложения

```bash
docker build -t bank-rest:latest .
```

### Запуск контейнера

```bash
docker run -p 8080:8080 \
  -e JWT_SECRET=your-secret \
  -e CARD_ENCRYPTION_KEY=your-key \
  -e SPRING_DATASOURCE_URL=jdbc:postgresql://host.docker.internal:5432/bank_db \
  bank-rest:latest
```

## 📝 Примеры запросов

### Создать карту (ADMIN)

```bash
curl -X POST http://localhost:8080/api/cards \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{
    "owner": "John Doe",
    "expiryDate": "2026-12-31",
    "balance": 5000.00
  }?userId=1'
```

### Получить свои карты (USER)

```bash
curl -X GET "http://localhost:8080/api/cards/my?page=0&size=10&status=ACTIVE" \
  -H "Authorization: Bearer <token>"
```

### Перевод между картами (USER)

```bash
curl -X POST "http://localhost:8080/api/cards/transfer?fromCardId=1&toCardId=2&amount=100" \
  -H "Authorization: Bearer <token>"
```

## 🆘 Troubleshooting

### Ошибка подключения к БД
```
Убедитесь, что PostgreSQL запущена и доступна на localhost:5432
Проверьте значения SPRING_DATASOURCE_* переменных окружения
```

### Ошибка шифрования при создании карты
```
Установите переменную окружения CARD_ENCRYPTION_KEY (минимум 16 символов)
export CARD_ENCRYPTION_KEY=1234567890123456
```

### Ошибка валидации JWT токена
```
Убедитесь, что JWT_SECRET одинаков на сервере и клиенте
Проверьте, что токен не истёк (TTL 24 часа)
```

## 👤 Автор

Ivan Serga

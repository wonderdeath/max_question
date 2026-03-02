# WebAuthn Passwordless Authentication Demo

Демонстрационное приложение для passwordless-аутентификации с использованием WebAuthn (FIDO2).

## Архитектура

```
┌──────────────────────┐       HTTPS        ┌─────────────────────────┐
│   React Frontend     │  ◄──────────────►  │   Spring Boot Backend   │
│   (client/)          │                    │   (server/)             │
│                      │                    │                         │
│  - Register Form     │   /api/auth/*      │  - AuthController       │
│  - Login Form        │   ────────────►    │  - WebAuthnService      │
│  - Dashboard         │                    │  - webauthn4j           │
│  - Basic/Advanced    │   ◄────────────    │  - JWT (jjwt)           │
│    mode toggle       │   JSON + JWT       │  - In-memory storage    │
└──────────────────────┘                    └─────────────────────────┘
     :3443 (HTTPS)                              :8443 (HTTPS)
```

### Технологии

| Компонент | Технологии |
|-----------|-----------|
| Frontend  | React 18, vanilla CSS |
| Backend   | Java 11, Spring Boot 2.7, Spring Security |
| WebAuthn  | webauthn4j 0.21.x |
| Токены    | JWT (jjwt 0.11) |
| Хранение  | In-memory (ConcurrentHashMap) |
| Контейнеры | Docker, Docker Compose |

### Сущности

- **User** — пользователь с уникальным username и userHandle
- **WebAuthnCredential** — привязанный к пользователю credential (неограниченное количество на пользователя)

## Флоу регистрации

```
1. Пользователь вводит username
2. Frontend → POST /api/auth/register/start { username }
3. Backend генерирует challenge, PublicKeyCredentialCreationOptions
4. Frontend вызывает navigator.credentials.create(options)
5. Браузер/аутентификатор создаёт ключевую пару
6. Frontend → POST /api/auth/register/finish { sessionId, credential }
7. Backend валидирует attestation через webauthn4j
8. Credential сохраняется в хранилище
```

## Флоу входа (аутентификации)

```
1. Пользователь вводит username (опционально — discoverable credentials)
2. Frontend → POST /api/auth/login/start { username }
3. Backend генерирует challenge, PublicKeyCredentialRequestOptions
4. Frontend вызывает navigator.credentials.get(options)
5. Аутентификатор подписывает challenge
6. Frontend → POST /api/auth/login/finish { sessionId, credential }
7. Backend валидирует assertion через webauthn4j
8. Backend выдаёт JWT токен
9. Frontend сохраняет JWT, показывает Dashboard
```

## Secure Context и WebAuthn

WebAuthn **требует** secure context (HTTPS). В данном проекте:

- **rpId**: `localhost` — Relying Party ID, совпадает с доменом
- **origin**: `https://localhost:3443` — origin фронтенда
- Используется self-signed сертификат для HTTPS
- При первом открытии браузер покажет предупреждение — нужно подтвердить исключение

### Важно

- `rpId` и `origin` фиксированы под `localhost`
- Аутентификатор настроен как `platform` (встроенный — Windows Hello, Touch ID и т.д.)
- Используются `residentKey: "required"` (discoverable credentials)
- `userVerification: "required"` для подтверждения личности

## UX-режимы

- **Basic** — минимальный интерфейс: формы регистрации и входа
- **Advanced** — расширенный UX:
  - Пошаговый wizard с отображением текущего шага
  - Подсказки по WebAuthn (autocomplete hints)
  - Отображение технических деталей (серверные опции, credential response, JWT payload)
  - Информация о secure context и origin

Переключение режима — кнопка в хедере.

## Запуск

### Через Docker Compose (рекомендуется)

```bash
# Генерация сертификатов (если ещё не сгенерированы)
mkdir -p certs
keytool -genkeypair -alias localhost -keyalg RSA -keysize 2048 \
  -storetype PKCS12 -keystore server/src/main/resources/keystore.p12 \
  -validity 3650 -storepass changeit \
  -dname "CN=localhost" -ext "SAN=dns:localhost,ip:127.0.0.1"

keytool -exportcert -alias localhost \
  -keystore server/src/main/resources/keystore.p12 \
  -storepass changeit -rfc -file certs/localhost.crt

openssl pkcs12 -in server/src/main/resources/keystore.p12 \
  -nocerts -nodes -passin pass:changeit -out certs/localhost.key

# Запуск
docker-compose up --build

# Frontend: https://localhost:3443
# Backend:  https://localhost:8443
```

### Локальный запуск (без Docker)

#### Backend

```bash
cd server
# Требуется Java 11+ и Maven
mvn spring-boot:run
# Сервер запустится на https://localhost:8443
```

#### Frontend

```bash
cd client
npm install
# Для HTTPS в development-режиме:
HTTPS=true SSL_CRT_FILE=../certs/localhost.crt SSL_KEY_FILE=../certs/localhost.key PORT=3443 npm start
# Приложение откроется на https://localhost:3443
```

При локальном запуске без Docker фронтенд обращается напрямую к бэкенду на `https://localhost:8443` (настроено CORS).

## API Endpoints

| Метод | URL | Описание |
|-------|-----|----------|
| POST | `/api/auth/register/start` | Начало регистрации |
| POST | `/api/auth/register/finish` | Завершение регистрации |
| POST | `/api/auth/login/start` | Начало аутентификации |
| POST | `/api/auth/login/finish` | Завершение аутентификации |
| GET  | `/api/protected/profile` | Защищённый ресурс (требует JWT) |

## Структура проекта

```
.
├── docker-compose.yml
├── certs/                          # SSL сертификаты
│   ├── localhost.crt
│   └── localhost.key
├── server/                         # Spring Boot backend
│   ├── pom.xml
│   ├── Dockerfile
│   └── src/main/java/com/example/webauthn/
│       ├── WebAuthnDemoApplication.java
│       ├── config/
│       │   ├── SecurityConfig.java
│       │   └── WebAuthnConfig.java
│       ├── controller/
│       │   ├── AuthController.java
│       │   └── ProtectedController.java
│       ├── dto/                    # Request DTOs
│       ├── model/
│       │   ├── User.java
│       │   └── WebAuthnCredential.java
│       ├── repository/
│       │   ├── UserRepository.java
│       │   └── ChallengeRepository.java
│       ├── security/
│       │   ├── JwtUtil.java
│       │   └── JwtAuthenticationFilter.java
│       └── service/
│           └── WebAuthnService.java
└── client/                         # React frontend
    ├── package.json
    ├── Dockerfile
    ├── nginx.conf
    ├── public/
    │   └── index.html
    └── src/
        ├── index.js
        ├── App.js
        ├── App.css
        ├── components/
        │   ├── RegisterForm.js
        │   ├── LoginForm.js
        │   ├── Dashboard.js
        │   ├── ModeToggle.js
        │   ├── StatusMessage.js
        │   └── TechDetails.js
        ├── context/
        │   └── AuthContext.js
        └── services/
            └── api.js
```

# 🧩 Home (Tour) Service — Spring Boot

## 📌 Описание проекта
**Home Service (Tour Service)** — это микросервис, отвечающий за управление туристическими турами
в системе туристического агентства.

Сервис:
- управляет турами (CRUD)
- поддерживает фильтрацию и поиск
- использует JWT-аутентификацию
- применяет ролевую модель доступа
- интегрирован с RabbitMQ
- использует AOP-логирование
- готов к деплою в Docker и Kubernetes

Проект является частью **микросервисной архитектуры**.

---

## ⚙️ Стек технологий
- Java 17+
- Spring Boot
- Spring Security
- JWT (jjwt)
- Spring Data JPA
- Hibernate
- RabbitMQ (AMQP)
- Lombok
- MapStruct
- AOP (AspectJ)
- MySQL
- Docker
- Kubernetes
- Minikube


---

---

## 🔐 Аутентификация и безопасность

### JWT
- JWT создаётся с использованием алгоритма **HS512**
- Хранится:
    - 🍪 в **HttpOnly cookie**
    - 📩 в **Authorization: Bearer**
- Содержит:
    - email пользователя
    - роли (`ROLE_USER`, `ROLE_ADMIN`, и т.д.)

---

### JwtFilter
- извлекает JWT из:
    - `Authorization` header
    - cookie `jwt`
- валидирует токен
- устанавливает `SecurityContext`

---

### SecurityConfig
- сессии: `STATELESS`
- CSRF отключён
- публичные endpoints:
    - `/api/auth/**`
    - `/auth/**`
    - `/oauth2/**`
- остальные запросы требуют аутентификацию

---

## 🌐 OAuth2 / OIDC
Поддержка входа через OAuth2 провайдера:

- автоматическое создание пользователя
- обновление данных при повторном входе
- генерация JWT после успешного login
- сохранение пользователя в БД

Используется:
- `CustomOAuth2UserService`
- `CustomOidcUser`

---

## 🐰 RabbitMQ

### Exchanges
- `auth.exchange`
- `log.exchange`
- `home.exchange`
- `booking.exchange`

---

### Queues
- `auth.travel.agency.queue`
- `log.travel.agency.queue`
- `home.travel.agency.queue`
- `booking.travel.agency.queue`

---

### Routing keys
- `auth.#`
- `log.#`
- `home.#`
- `booking.#`

---

### Назначение
- 📢 события регистрации пользователя
- 📢 события успешного логина
- 📜 централизованное логирование
- 🔄 взаимодействие с другими сервисами

---

## 📊 Логирование (AOP)

### LoggingAspect
- логирует вход и выход методов
- параметры и результат выполнения
- время выполнения

### DetailedLoggingAspect
- поддерживает вложенные вызовы
- визуализация иерархии вызовов
- предупреждение о медленных методах
- маскирование чувствительных данных:
    - password
    - token
    - secret

---

## 🐳 Docker
Auth Service упакован в Docker-контейнер:

- изолированная среда выполнения
- независимый запуск сервиса
- удобная интеграция с CI/CD
- готовность к Kubernetes

---

## ☸️ Kubernetes
Сервис разворачивается в Kubernetes:

- Deployment
- Service (ClusterIP)
- ConfigMap / Secret
- ReplicaSet для масштабирования

---

## 🧪 Minikube
Используется для локальной разработки:

- запуск Kubernetes-кластера
- тестирование Auth Service
- проверка взаимодействия с RabbitMQ и БД

---

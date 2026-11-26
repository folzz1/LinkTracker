# LinkTracker

Учебный проект Академии бэкенда Т-Банка, 2025 год. Пользователь подписывается в Telegram на репозиторий GitHub или вопрос Stack Overflow. Бот присылает уведомления о новых pull requests, issues, ответах и комментариях.

[Т-Образование — Т-Академия](https://education.tbank.ru/academy/t-academy/)

## Архитектура

- **Bot** обрабатывает команды, хранит подписки в PostgreSQL и отправляет уведомления в Telegram. Для команды `/list` кеширует список подписок в Redis.
- **Scrapper** раз в минуту читает подписки из PostgreSQL, проверяет GitHub и Stack Overflow и передаёт события в Bot.
- **Доставка событий** идёт по HTTP на `POST /notifications` или через топик Kafka `link_updates`. У Scrapper можно выбрать основной канал. При ошибке отправки сервис переключается на другой.

```mermaid
flowchart TB
    Telegram["Telegram"] <-->|Команды и уведомления| Bot["Bot"]
    Bot -->|Список подписок| Redis["Redis"]
    Bot -->|Подписки| Postgres["PostgreSQL"]
    Scrapper["Scrapper"] -->|Чтение подписок| Postgres
    Scrapper -->|Проверка обновлений| Sources["GitHub и Stack Overflow"]
    Scrapper -->|HTTP или Kafka| Bot
```

**Стек** · Java 23, Spring Boot 3.4, Maven, PostgreSQL, Spring Data JPA, JdbcTemplate, Liquibase, Redis, Apache Kafka, Actuator, Micrometer и Prometheus.

В двух локальных прогонах с 25 подписками прогретый Redis-кеш сократил p95 подготовки ответа `/list` примерно на 87%. Измерялось время подготовки сообщения до отправки в Telegram.

## Локальный запуск

Нужны JDK 23 и Docker. Команды ниже рассчитаны на Bash и выполняются из корня репозитория. Java-приложения запускаются на хосте, PostgreSQL, Redis и Kafka — в контейнерах.

### 1. Настройте окружение

Создайте в корне файл `.env` и подставьте токены для Telegram-бота и GitHub API. Для первого прогона подойдёт публичный репозиторий GitHub с доступом на чтение. Файл `.env` указан в `.gitignore`.

```bash
POSTGRES_DB=linktracker
POSTGRES_USER=linktracker
POSTGRES_PASSWORD='linktracker-local'

DB_HOST=127.0.0.1
DB_PORT=5432
DB_NAME="$POSTGRES_DB"
DB_USER="$POSTGRES_USER"
DB_PASSWORD="$POSTGRES_PASSWORD"

TELEGRAM_TOKEN='your-telegram-bot-token'
GITHUB_TOKEN='your-github-token'
SO_TOKEN_KEY=''
SO_ACCESS_TOKEN=''
```

Переменные Stack Overflow можно оставить пустыми. Текущий клиент запрашивает публичные данные через Stack Exchange API.

[BotFather](https://t.me/botfather) · [Документация по токенам GitHub](https://docs.github.com/en/authentication/keeping-your-account-and-data-secure/managing-your-personal-access-tokens)

Загрузите переменные в каждом терминале, из которого будете запускать компоненты.

```bash
set -a
source .env
set +a
```

### 2. Поднимите инфраструктуру

```bash
docker run -d --name linktracker-postgres \
  -p 127.0.0.1:5432:5432 \
  -e POSTGRES_DB -e POSTGRES_USER -e POSTGRES_PASSWORD \
  postgres:16

docker run -d --name linktracker-redis \
  -p 127.0.0.1:6379:6379 redis:7

docker run -d --name linktracker-kafka \
  -p 127.0.0.1:9092:9092 apache/kafka:3.9.1
```

После старта Kafka создайте топики для обновлений и сообщений, которые Scrapper не смог обработать. [Руководство Apache Kafka 3.9](https://kafka.apache.org/39/getting-started/quickstart/)

```bash
for topic in link_updates link_updates_dlq; do
  docker exec linktracker-kafka /opt/kafka/bin/kafka-topics.sh \
    --bootstrap-server localhost:9092 \
    --create --if-not-exists --topic "$topic" \
    --partitions 1 --replication-factor 1
done
```

### 3. Соберите модули

В текущей версии Bot перед сборкой раскомментируйте строку `@EnableConfigurationProperties({BotConfig.class})` над классом в [BotApplication.java](./bot/src/main/java/backend/academy/bot/BotApplication.java).

```bash
./mvnw -DskipTests -Dspring-boot.repackage.skip=true clean install
```

Этот режим сохраняет обычный JAR Scrapper в локальном репозитории Maven, чтобы Bot мог использовать классы DTO из него.

### 4. Запустите Scrapper и Bot

Сначала запустите Scrapper. Liquibase подготовит таблицы PostgreSQL при первом старте.

```bash
./mvnw -pl scrapper -Denforcer.skipRules=ReactorModuleConvergence spring-boot:run \
  -Dspring-boot.run.arguments="--access-type=SQL --scrapper.message-transport=http"
```

После запуска Scrapper откройте второй терминал, загрузите `.env` и запустите Bot.

```bash
./mvnw -pl bot -Denforcer.skipRules=ReactorModuleConvergence spring-boot:run \
  -Dspring-boot.run.arguments="--access-type=SQL --spring.main.allow-bean-definition-overriding=true"
```

`--access-type=SQL` выбирает реализацию работы с подписками через JdbcTemplate. В текущей версии Bot два объявления `cacheManager`, поэтому для локального запуска используется параметр переопределения бинов. Проверка полного набора модулей Maven выполняется на шаге сборки.

Чтобы выбрать Kafka основным каналом доставки, запустите Scrapper с `--scrapper.message-transport=kafka`.

| Приложение | REST API | Метрики Prometheus |
| --- | --- | --- |
| Bot | [Swagger UI](http://localhost:8080/swagger-ui) | [Порт 8082](http://localhost:8082/actuator/prometheus) |
| Scrapper | [Swagger UI](http://localhost:8081/swagger-ui) | [Порт 8083](http://localhost:8083/actuator/prometheus) |

## Пример работы

1. Отправьте боту `/start`.
2. Введите `/track`, отправьте ссылку на репозиторий GitHub или вопрос Stack Overflow, затем введите тег, например `java`.
3. Проверьте список подписок командой `/list`. Scrapper проверяет обновления примерно раз в минуту.
4. Чтобы удалить подписку, отправьте `/untrack` и её URL.

## Тесты

В репозитории есть unit-тесты планировщика и обоих направлений переключения HTTP ↔ Kafka, а также интеграционные тесты с Testcontainers. По отчёту JaCoCo unit-тесты покрывают 75% строк класса `LinkCheckerScheduler`.

```bash
./mvnw -pl scrapper -am \
  -Dtest=LinkCheckerSchedulerTest,FailoverNotificationServiceTest,FailoverNotificationServiceKafkaPrimaryTest \
  -Dsurefire.failIfNoSpecifiedTests=false test
```

[Дополнительные материалы по проекту](./HELP.md)

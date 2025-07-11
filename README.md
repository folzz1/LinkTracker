![Build](https://github.com/central-university-dev/backend-academy-2025-spring-template/actions/workflows/build.yaml/badge.svg)

# Link Tracker

<!-- этот файл можно и нужно менять -->

Проект сделан в рамках курса Академия Бэкенда.

Приложение для отслеживания обновлений контента по ссылкам.
При появлении новых событий отправляется уведомление в Telegram.

Проект написан на `Java 23` с использованием `Spring Boot 3`.

Проект состоит из 2-х приложений:
* Bot
* Scrapper

Для работы требуется БД `PostgreSQL`. Присутствует опциональная зависимость на `Kafka`.

Для дополнительной справки: [HELP.md](./HELP.md)

# Бот для отслеживания ссылок

Telegram-бот для отслеживания изменений на GitHub и StackOverflow.

## Как запустить

### 1. Подготовка окружения

- Убедитесь, что у вас установлены:
  - Java 23
  - Maven
  - PostgreSQL
  - Kafka

### 2. Получение токенов и настройка переменных окружения

Для работы приложения вам понадобятся следующие токены:

- **GitHub Token**:
  1. Перейдите на [GitHub Developer Settings](https://github.com/settings/tokens).
  2. Создайте новый токен с правами `repo` и `read:org`.
  3. Сохраните токен в безопасном месте.
- **StackOverflow API Key и Access Token**:
  1. Зарегистрируйтесь на [StackApps](https://stackapps.com/).
  2. Создайте новое приложение, чтобы получить API Key.
  3. Для получения Access Token используйте [OAuth 2.0](https://api.stackexchange.com/docs/authentication).
- **Telegram Bot Token**:
  1. Создайте нового бота через [BotFather](https://t.me/botfather) в Telegram.
  2. Сохраните выданный токен.

### 3. Настройка переменных окружения в IDE

#### IntelliJ IDEA

1. Откройте настройки конфигурации запуска вашего проекта.
2. В разделе `Environment Variables` добавьте следующие переменные:
   - `GITHUB_TOKEN`: ваш GitHub токен.
   - `STACKOVERFLOW_KEY`: ваш StackOverflow API Key.
   - `STACKOVERFLOW_ACCESS_TOKEN`: ваш StackOverflow Access Token.
   - `TELEGRAM_TOKEN`: ваш Telegram Bot токен.

Пример:
GITHUB_TOKEN=ваш_токен;
STACKOVERFLOW_KEY=ваш_ключ;
STACKOVERFLOW_ACCESS_TOKEN=ваш_токен;
TELEGRAM_TOKEN=ваш_токен

### 4. Запуск приложения

#### Запуск через IDE

- Откройте проект в IntelliJ IDEA.
- Убедитесь, что выбрана правильная конфигурация запуска для каждого приложения (Bot и Scrapper).
- Нажмите кнопку "Run" (зелёный треугольник) для запуска каждого приложения.

#### Запуск через командную строку

- Используйте Maven для сборки проекта:

  ```bash
  mvn clean install
  ```
- Запустите оба приложения (Bot и Scrapper) с помощью команд:

  ```bash
  java -jar target/scrapper.jar
  java -jar target/bot.jar
  ```


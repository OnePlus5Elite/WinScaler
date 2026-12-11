# Публикация тестов через Cloudflare Worker

Воркер принимает отчёт теста производительности из приложения и коммитит его в репозиторий
сайта `OnePlus5Elite/WinScaler-web`:

- `imagenes/tests/<id>/1..3.jpg` — скриншоты;
- `datos/tests/<id>.json` — полный отчёт;
- `datos/tests/index.json` — список тестов;
- `tests.html` — страница просмотра (создаётся при первой публикации).

Токен GitHub хранится только в секретах воркера, в APK его нет.

## Что нужно

- Бесплатный аккаунт Cloudflare.
- Fine-grained PAT для `OnePlus5Elite/WinScaler-web` с правами:
  - `Contents: Read and write`;
  - `Metadata: Read-only`.
- В репозитории сайта не должно быть защиты ветки `main`, которая запрещает прямую запись этому токену.

## Деплой через панель Cloudflare

1. Откройте <https://dash.cloudflare.com/> → **Workers & Pages** → **Create** → **Worker**.
2. Вставьте содержимое `src/index.js` в редактор и нажмите **Deploy**.
3. Откройте **Settings → Variables and Secrets** и добавьте:
   - `GITHUB_REPO` = `OnePlus5Elite/WinScaler-web`
   - `GITHUB_BRANCH` = `main`
   - `PUBLIC_BASE` = `https://oneplus5elite.github.io/WinScaler-web/`
   - `MAX_INDEX` = `200`
   - `ALLOWED_ORIGIN` = `*`
   - `GITHUB_TOKEN` = токен PAT (нажмите **Encrypt**).
4. Скопируйте адрес вида `https://winscaler-tests.<аккаунт>.workers.dev`.

## Деплой через Wrangler

```sh
cd server/cloudflare-worker
npm install
npx wrangler login
npx wrangler secret put GITHUB_TOKEN
npx wrangler deploy
```

`GITHUB_TOKEN` вводится один раз как секрет. Остальные значения уже в `wrangler.toml`.

## Проверка

```sh
curl -s https://winscaler-tests.<аккаунт>.workers.dev/
```

Должно вернуть `{"ok":true,"service":"winscaler-tests"}`.

## Подключение приложения

Публичный адрес воркера — не секрет, его можно вшивать в APK. После деплоя укажите его при сборке:

```sh
PERF_PUBLISH_URL=https://winscaler-tests.<аккаунт>.workers.dev /bin/sh /tmp/hefesto-build-.../build
```

или добавьте в `local.properties`:

```properties
perfPublishUrl=https://winscaler-tests.<аккаунт>.workers.dev
```

Адрес `https://game-test.oneplus15-8gen5.workers.dev` зашит в `PerfTestRunner` как значение по
умолчанию: после теста отчёт уходит автоматически, без токена и настроек. `PERF_PUBLISH_URL` или
`perfPublishUrl` переопределяют его при необходимости. Поле «Настроить» в приложении видно только
в dev-сборках (`DEV_FEATURES`) и нужно для проверки другого адреса.

## Ограничения

- Воркер принимает 0–3 JPEG-скриншота, каждый до 3 МБ, общий размер до 8 МБ, тело запроса до 12 МБ.
- Один запрос в минуту с одного IP. Тест длится 9 минут, поэтому этого достаточно; при необходимости
  добавьте правило Rate limiting в Cloudflare.
- Запись идёт напрямую в `main`. Если включена защита ветки, разрешите токену обход или делайте PR.
- GitHub Pages обновляется через минуту после коммита.
- На бесплатном тарифе Workers ограничено CPU-время. Если в логах появляется ошибка `1102`,
  уменьшите размер скриншотов или подключите платный тариф.

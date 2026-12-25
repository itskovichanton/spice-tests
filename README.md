# aSPICE и тестовый SPICE-стенд

Android-клиент SPICE и SPICE-сервер в Docker, к которому он подключается.

## 1. Как запускать

Один раз [подготовьте систему](#2-подготовка-системы), затем в папке репозитория:

```bash
make build-demo
```

Команда скачает всё недостающее (JDK 21, Android SDK, библиотеки SPICE), соберёт debug-приложение,
соберёт и запустит стенд. В конце она напечатает пути к APK и настройки подключения.

Если Android SDK на компьютере ещё не было, при первом запуске нужно принять лицензии Google:
отвечайте `y`. Без вопросов, если вы с лицензиями согласны:

```bash
ACCEPT_ANDROID_LICENSES=yes make build-demo
```

### Подключиться из эмулятора

Создайте и запустите эмулятор в Android Studio (Device Manager), затем:

```bash
make install
```

```bash
make connect
```

В WSL эти две команды обычно не видят эмулятор, запущенный в Windows. Тогда перетащите APK на окно
эмулятора (путь для Windows печатает `make apk-path`) и создайте подключение вручную:

| Поле | Значение |
|---|---|
| Connection Type | SPICE |
| SPICE Server | `10.0.2.2` (так эмулятор видит компьютер) |
| Port | пусто |
| TLS Port | `5901` |
| SPICE Password | `stand-test` |
| Do not verify the server certificate (insecure) | включить |

Стенд доступен только с этого же компьютера, с телефона к нему не подключиться.

Если APK не ставится с ошибкой `INSTALL_FAILED_UPDATE_INCOMPATIBLE`, удалите с устройства старую
версию: она собрана на другом компьютере и подписана другим ключом.

### Все команды

| Команда | Что делает |
|---|---|
| `make build-demo` | всё сразу: приложение и стенд |
| `make build-app` | собирает приложение и печатает пути к APK |
| `make apk-path` | печатает пути к уже собранным APK |
| `make build-stand` | собирает и запускает стенд, печатает настройки подключения |
| `make stand-down` | останавливает стенд |
| `make install` | ставит приложение в запущенный эмулятор |
| `make connect` | открывает стенд в эмуляторе, с проверкой сертификата |
| `make link` | печатает ссылку `rbi://` на стенд |
| `make test` | запускает модульные тесты |

Порт и пароль стенда меняются переменными, одинаковыми для `build-stand`, `link` и `connect`:

```bash
SPICE_TLS_PORT=5902 SPICE_PASSWORD=secret make build-stand
```

## 2. Подготовка системы

Нужны `git`, `make`, `curl` и работающий Docker. JDK и Android SDK ставить не надо: если их нет,
`make` скачает их в `~/.cache/spice-demo`, не меняя систему. Уже установленный Android SDK будет
использован, недостающие пакеты добавятся в него.

Требования: 8 ГБ памяти, около 10 ГБ на диске, интернет. На Linux и в WSL нужен процессор x86_64:
для ARM Google не выпускает инструменты сборки. Mac подходит любой.

После подготовки проверьте Docker. Команда должна работать без `sudo`:

```bash
docker info
```

### Windows

Сборка идёт в WSL, а эмулятор работает в самой Windows.

1. В PowerShell от имени администратора установите WSL и перезагрузите компьютер:

   ```powershell
   wsl --install -d Ubuntu
   ```

2. Установите [Android Studio](https://developer.android.com/studio), она нужна для эмулятора.
3. Откройте Ubuntu из меню «Пуск» и выполните шаги раздела WSL.

### WSL

1. Поставьте Docker одним из двух способов:
   - Docker Desktop в Windows. В Settings → Resources → WSL integration включите свой дистрибутив.
   - Docker прямо в WSL, по разделу Ubuntu или Debian ниже. Перед этим проверьте, что в
     `/etc/wsl.conf` есть строки `[boot]` и `systemd=true`. Если добавили их, выполните в
     PowerShell `wsl --shutdown` и откройте WSL снова.
2. Поставьте остальное:

   ```bash
   sudo apt update && sudo apt install -y git make curl
   ```

3. Клонируйте репозиторий в домашнюю папку WSL, а не на диск `/mnt/c`: там сборка намного медленнее.

### Ubuntu

```bash
sudo apt update && sudo apt install -y git make curl docker.io
```

```bash
sudo systemctl enable --now docker && sudo usermod -aG docker $USER
```

Выйдите из системы и войдите снова, чтобы группа `docker` заработала. В WSL вместо этого выполните
в PowerShell `wsl --shutdown`.

### Debian

То же, что для Ubuntu. Если нет `sudo`, выполните команды от `root`, подставив вместо `$USER` имя
своего пользователя.

### РЕД ОС

```bash
sudo dnf install -y git make curl tar gzip docker-ce docker-ce-cli
```

```bash
sudo systemctl enable --now docker && sudo usermod -aG docker $USER
```

Выйдите из системы и войдите снова. Подробности — в
[базе знаний РЕД ОС](https://redos.red-soft.ru/base/redos-8_0/8_0-administation/8_0-containers/8_0-docker-install/).

### macOS

1. Поставьте `git` и `make`:

   ```bash
   xcode-select --install
   ```

2. Установите и запустите [Docker Desktop](https://www.docker.com/products/docker-desktop/).
3. Для эмулятора установите [Android Studio](https://developer.android.com/studio).

## 3. Структура проекта

| Путь | Что там |
|---|---|
| `Makefile` | все команды проекта |
| `scripts/gradle.sh` | докачивает JDK, Android SDK и библиотеки, затем запускает Gradle |
| `scripts/apk-path.sh`, `scripts/sdk.sh` | печать путей к APK, поиск Android SDK |
| `download-prebuilt-dependencies.sh` | скачивает готовые библиотеки SPICE и GStreamer |
| `docker/spice-stand/` | стенд: образ с рабочим столом и SPICE-сервером, скрипт `stand.sh` |
| `freeaSPICE-app/` | приложение: манифест и сборка APK |
| `bVNC/` | экраны, настройки, подключение, SSH-туннель, проверка TLS, тесты |
| `remoteClientLib/` | связь с нативной библиотекой SPICE |
| `pubkeyGenerator/` | экран SSH-ключей |
| `common/` | работа с базой данных |

Имена `bVNC` и `com.undatech.opaque` достались от
[исходного проекта](https://github.com/iiordanov/remote-desktop-clients). Класс
`com.undatech.opaque.SpiceCommunicator` переименовывать нельзя: нативная библиотека ищет его по имени.
Лицензии — в `LICENSE` и файлах `COPYRIGHT`.

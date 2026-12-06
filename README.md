# AR-DY001

Главный экран для Android TV и проекторов. Первый целевой аппарат — проектор на Newlink LT6XX / HiSilicon Hi3751V350 с Android TV 12. Приложение написано на Java и использует стандартные компоненты Android.

- Главный экран с полноэкранными обоями. Сверху часы, дата, управление подключениями, обои, поиск и настройки. Внизу полупрозрачная панель с первым рядом приложений. Стрелки пульта перемещают фокус, **ОК** открывает приложение.
- Плитка **YouTube** открывает установленный SmartTube Stable или Beta. SmartTube устанавливается отдельно из [репозитория разработчика](https://github.com/yuliskov/SmartTube).
- Шестерёнка открывает полноэкранные настройки. Кнопка **Назад** возвращает на предыдущий экран.
- Значки Wi-Fi и Bluetooth слева открывают системные настройки. Для отображения состояния Bluetooth на Android 12 и новее нужно разрешение **Устройства поблизости**. Его можно запросить из меню значка Bluetooth.
- Магазин Newlink, Bluetooth‑динамик, iOS Cast и Miracast находятся в разделе **Настройки → Приложения проектора**. OfficeSuite не отображается в AR-DY001.

Лаунчер работает локально. Порядок, оформление и импортированное фото хранятся на устройстве. У приложения нет разрешения на интернет, службы спецвозможностей или системных привилегий.

## Оформление

| Путь | Что можно изменить |
| --- | --- |
| **Настройки → Оформление** | От 4 до 7 плиток в ряду, ТВ-баннеры или квадратные карточки, размер значков, подписи и прозрачность панели |
| **Настройки → Плитки и порядок** | Выбрать приложение, задать позицию, поменять название, цвет или значок |
| **Долгое нажатие ОК на плитке** | Открыть тот же редактор плитки с домашнего экрана |
| **Настройки → Скрытые плитки** | Вернуть скрытую плитку |
| **Обои** на верхней панели или **Настройки → Обои** | Встроенная галерея, импорт фото и MP4, затемнение и выключатель движения |

На широких плитках используются ТВ-баннеры установленных приложений. У приложений без баннера отображаются значок и название. Свои цвета, названия и монограммы также отображаются на карточках. Для квадратного вида выберите **Настройки → Оформление → Форма плиток → Квадратные**.

Положите фото или MP4 в `Download` или на USB‑накопитель и выберите файл через окно Android. Видео до 100 МиБ и Full HD зацикливается без звука. Воспроизведение приостанавливается при запуске другого приложения. Выключатель **Движение фона** показывает первый кадр видео или статичную версию встроенной сцены. AR-DY001 сохраняет локальную копию файла. Если прошивка поставляется без файлового диалога, можно пользоваться встроенной галереей.

### Источники дизайна и обоев

Визуальный референс — [Secreto TV Launcher](https://github.com/mohamedlalah/SecretoTVLauncher). Анимированные сцены AR-DY001 рисуются приложением и доступны без интернета.

- **Денали** — [Alaska's Mt Denali landscape](https://commons.wikimedia.org/wiki/File:Alaska%27s_Mt_Denali_landscape.jpg), автор Cmccleanon, [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/). Фотография кадрирована до 16:9, уменьшена и перекодирована в WebP. Этот графический файл распространяется на условиях CC BY-SA 4.0.

## Установка и первый запуск

Требуется Android 8.0 (API 26) или новее. Используйте [Android SDK Platform-Tools](https://developer.android.com/tools/releases/platform-tools) и включите ADB на проекторе. В PowerShell, открытом в папке Platform-Tools, выполните:

```powershell
$projector = 'IP_ПРОЕКТОРА:ПОРТ_ADB'
.\adb.exe connect $projector
.\adb.exe -s $projector install 'ПУТЬ_К_APK'
.\adb.exe -s $projector shell am start -n io.github.roblencheg.ardy001/.HomeActivity
```

Для обновления с совместимой подписью добавьте флаг `-r` к команде `install`. Первый запуск через `am start` открывает AR-DY001 как обычное приложение. Проверьте перемещение фокуса, запуск SmartTube и возврат на заводской экран. Исходный YouTube и заводские приложения остаются установлены. Штатный YouTube скрыт только из сетки AR-DY001, где его заменяет плитка SmartTube.

После проверки откройте **Настройки → Лаунчер по умолчанию → Назначить AR-DY001** и подтвердите выбор Android. В разделе указан текущий обработчик Home, который сообщает Android. Если прошивка Newlink не показывает выбор, назначьте обработчик через ADB:

```powershell
.\adb.exe -s $projector shell cmd package set-home-activity --user 0 io.github.roblencheg.ardy001/.HomeActivity
.\adb.exe -s $projector shell cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME
.\adb.exe -s $projector shell input keyevent KEYCODE_HOME
```

Если `resolve-activity` показывает `io.github.roblencheg.ardy001/.HomeActivity`, Android выбрал AR-DY001. Отдельно проверьте физическую кнопку Home и запуск после перезагрузки. Некоторые версии Newlink могут вызвать заводской экран напрямую, даже если Android выбрал другой обработчик. Если такое происходит, сохраните вывод `resolve-activity` и текущий экран после нажатия кнопки:

```powershell
.\adb.exe -s $projector shell dumpsys window | Select-String 'mCurrentFocus|mFocusedApp'
```

## Прошивка Newlink возвращает заводской экран по Home

Для прошивок, которые напрямую запускают `com.newlink.overseaslauncher/.activity.MainActivity`, в репозитории есть отдельное приложение **AR-DY001 · Возврат Home**. Home Relay 1.3.0 открывает AR-DY001 Preview, если тот установлен, или основной AR-DY001. С версии 1.2.0 служба обрабатывает кнопку Home до появления заводского экрана, если прошивка передаёт событие кнопки Android. Для прошивок, которые запускают заводское окно напрямую, действует возврат при его появлении, поэтому оно может ненадолго мелькнуть. Доступ к содержимому окон отключён.

Откройте приложение **Возврат Home** и включите **Возврат Home в AR-DY001** в списке служб спецвозможностей. Если прошивка Newlink пропускает этот экран, можно включить ту же службу через уже подключённый ADB. Команды для владельца проектора сохраняют остальные службы:

```powershell
$u = (.\adb.exe -s $projector shell am get-current-user | Out-String).Trim()
if ($u -notmatch '^\d+$') { throw 'Не удалось определить активного пользователя Android' }
$relay = 'io.github.roblencheg.ardhome/.HomeRelayService'
$fullRelay = 'io.github.roblencheg.ardhome/io.github.roblencheg.ardhome.HomeRelayService'
.\adb.exe -s $projector shell am start --user $u -n io.github.roblencheg.ardhome/.RelayActivity
$raw = .\adb.exe -s $projector shell settings --user $u get secure enabled_accessibility_services
if ($LASTEXITCODE -ne 0) { throw 'Не удалось прочитать список служб' }
$others = @(($raw | Out-String).Trim() -split ':' | Where-Object { $_ -and $_ -notin @('null', $relay, $fullRelay) })
if ($others.Count) {
    .\adb.exe -s $projector shell settings --user $u put secure enabled_accessibility_services ($others -join ':')
} else {
    .\adb.exe -s $projector shell settings --user $u delete secure enabled_accessibility_services
}
if ($LASTEXITCODE -ne 0) { throw 'Не удалось отключить Home Relay для переподключения' }
Start-Sleep -Seconds 1
.\adb.exe -s $projector shell settings --user $u put secure enabled_accessibility_services (($others + $relay) -join ':')
if ($LASTEXITCODE -ne 0) { throw 'Не удалось заново включить Home Relay' }
.\adb.exe -s $projector shell settings --user $u put secure accessibility_enabled 1
if ($LASTEXITCODE -ne 0) { throw 'Не удалось включить спецвозможности' }
```

Проверьте физическую кнопку Home из другого приложения и после перезагрузки. В `adb logcat -d -s ARDHomeRelay:I` строка `Connected` подтверждает подключение службы, сообщение с `(key)` означает прямую обработку кнопки, а `(window)` — возврат по появлению заводского экрана. Предварительный выбор главного экрана в Android для работы службы не требуется. Кнопка **Открыть заводской экран на минуту** временно приостанавливает возврат. Кнопка **Открыть AR-DY001** возобновляет его сразу. Чтобы полностью отключить возврат, выключите службу в спецвозможностях или удалите пакет `io.github.roblencheg.ardhome`.

## Обои «Камин»

AR-DY001 Preview 0.4.1 можно установить рядом с основной версией. У Preview отдельные настройки и плитки. В первой сессии открыт встроенный фон «Камин». Он доступен в разделе **Обои** и зацикливается при включённом пункте **Движение фона**. На Android 9 и новее используется анимированный WebP. На Android 8 отображается статичный кадр. Импорт MP4 остаётся доступен, в том числе из помощника.

Для подготовки ресурсов запустите `bash home-relay/prepare-fireplace.sh` (нужны curl, FFmpeg с libx264 и libwebp, ffprobe). Скрипт создаёт WebP для лаунчера и MP4 для помощника. Для сборки Preview и помощника выполните `gradle -PparallelPreview :app:assembleDebug :home-relay:assembleDebug`.

Источник — [Kaminfeuer](https://commons.wikimedia.org/wiki/File:Kaminfeuer.webm), автор Larvis, [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/). Добавлен плавный переход в конце цикла. Анимация уменьшена до 480×270 и перекодирована в WebP без звука, из неё подготовлен статичный кадр. Версия 360p в MP4 использует H.264 Baseline и тихую аудиодорожку, оригинальный звук заменён тишиной. Эти файлы распространяются на той же лицензии.

## Возврат

На устройстве Newlink с главным экраном `com.newlink.nlprovision/.MainActivity`:

```powershell
.\adb.exe -s $projector shell cmd package set-home-activity --user 0 com.newlink.nlprovision/.MainActivity
.\adb.exe -s $projector shell input keyevent KEYCODE_HOME
```

Если имя штатного компонента отличается, сохраните его до смены лаунчера командой `resolve-activity` из предыдущего раздела. Если нужно полностью удалить AR-DY001 вместе с его избранным, выполните `adb uninstall io.github.roblencheg.ardy001`.

## Сборка

Нужны JDK 17, Android SDK Platform 35 и Gradle 8.9. Можно открыть проект в Android Studio и собрать вариант `debug`, либо выполнить:

```sh
gradle :app:assembleDebug :app:testDebugUnitTest
```

Результат — `app/build/outputs/apk/debug/app-debug.apk`. Чтобы обновить уже установленную копию с сохранением настроек, следующую сборку нужно подписать тем же ключом и установить с `adb install -r`.

## Статус

0.4.1 Preview — встроенный анимированный фон «Камин» и поддержка Home Relay 1.3.0. Воспроизведение и возврат из сторонних приложений нужно проверить на проекторе Newlink.

0.4.0 — новый главный экран, широкие ТВ-карточки, анимированные сцены и локальные видеообои. На целевой прошивке Newlink нужно отдельно проверить декодирование MP4, файловый диалог и выбор обработчика Home.

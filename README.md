# AR-DY001

Главный экран для Android TV и проекторов. Первый целевой аппарат — проектор на Newlink LT6XX / HiSilicon Hi3751V350 с Android TV 12. Приложение написано на Java и использует стандартные компоненты Android.

- Плитка **YouTube** открывает установленный SmartTube Stable или Beta. SmartTube устанавливается отдельно из [репозитория разработчика](https://github.com/yuliskov/SmartTube).
- Стрелки пульта перемещают фокус, **ОК** открывает приложение. Удержание **ОК** на карточке приложения добавляет его в избранное или убирает оттуда.
- Лаунчер показывает приложения, которые Android объявляет доступными для запуска с главного экрана. Избранное хранится на устройстве.
- Через **Настройки** можно открыть настройки Android, запросить выбор главного экрана и попробовать вернуться на заводской экран Newlink.

Лаунчер работает локально, без Home Assistant, сервера и доступа к интернету. Просмотр видео выполняет установленный видеоклиент. У самого лаунчера нет разрешений на сеть, службы спецвозможностей или системных привилегий.

## Установка и первый запуск

Требуется Android 8.0 (API 26) или новее. Используйте [Android SDK Platform-Tools](https://developer.android.com/tools/releases/platform-tools) и включите ADB на проекторе. В PowerShell, открытом в папке Platform-Tools, выполните:

```powershell
$projector = 'IP_ПРОЕКТОРА:ПОРТ_ADB'
.\adb.exe connect $projector
.\adb.exe -s $projector install 'ПУТЬ_К_APK'
.\adb.exe -s $projector shell am start -n io.github.roblencheg.ardy001/.HomeActivity
```

Первый запуск открывает AR-DY001 как обычное приложение. Проверьте перемещение фокуса, запуск SmartTube и возврат на заводской экран. Исходный YouTube и заводские приложения остаются установлены. Штатный YouTube скрыт только из сетки AR-DY001, где его заменяет плитка SmartTube.

После проверки откройте **Настройки → Выбрать главный экран** в AR-DY001. Если прошивка предложит выбор, назначьте AR-DY001. Если прошивка Newlink пропускает выбор, проверьте поддержку назначения через ADB:

```powershell
.\adb.exe -s $projector shell cmd package set-home-activity --user 0 io.github.roblencheg.ardy001/.HomeActivity
.\adb.exe -s $projector shell cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME
.\adb.exe -s $projector shell input keyevent KEYCODE_HOME
```

Поддержка смены главного экрана зависит от прошивки. Если команда завершилась ошибкой или Home возвращает заводской интерфейс, используйте AR-DY001 как обычное приложение. Проверка открытием через ADB и проверка кнопкой Home — два разных шага. Проверьте кнопку Home повторно после перезагрузки.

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
gradle :app:assembleDebug
```

Результат — `app/build/outputs/apk/debug/app-debug.apk`. Чтобы обновить уже установленную копию с сохранением настроек, следующую сборку нужно подписать тем же ключом и установить с `adb install -r`.

## Статус

0.1.0 — первая сборка для ручной проверки на проекторе. Нужна проверка навигации с пульта, запуска обоих вариантов SmartTube и выбора главного экрана на реальной прошивке Newlink. В репозитории только исходники AR-DY001 и документация.

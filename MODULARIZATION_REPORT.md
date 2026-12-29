# Проверка модулей Wandering Table

## До переноса

Ревизия 8e1134f. Прямые зависимости основного кода по объявлениям Gradle, без KSP и тестовых source sets.

| Модуль | Зависимости |
|---|---|
| :app | :core:uikit, :core:presentation, :core:domain, :core:remote-compose, :feature:auth, :feature:main, :data:auth, :data:main, :data:notification |
| :remote-ui:authoring | :core:deeplink, :core:domain, :core:uikit |
| :remote-ui:content | :remote-ui:authoring |
| :remote-ui:publisher | :remote-ui:content |
| :remote-ui:desktop | — |
| :remote-ui:registry | — |
| :remote-ui:prototype | :core:uikit, :remote-ui:content |
| :core:deeplink | — |
| :core:domain | :core:deeplink |
| :core:presentation | :core:domain |
| :core:remote-compose | :core:domain, :core:data, :core:network |
| :core:data | :core:domain |
| :core:network | — |
| :core:uikit | — |
| :feature:auth | :core:domain, :core:presentation, :core:uikit |
| :feature:main | :core:domain, :core:presentation, :core:remote-compose, :core:uikit |
| :data:auth | :core:domain, :core:data, :core:network |
| :data:main | :core:domain, :core:data, :core:network |
| :data:notification | :core:domain, :core:data, :core:network |

## Чистая установка

Использовать отдельный пустой AVD и тестовый сервер с двумя аккаунтами. Для нового AVD установить debug APK, войти, открыть каталог, оба расписания, историю, столы, профиль, новости и документы. Изменить настройки, доставить один push дважды. Остановить процесс, отключить сеть и запустить снова. Проверить сессию, порядок и содержимое кешей и настройки. Повторить с русским и английским интерфейсом и обеими темами. Не публиковать документы на рабочий сервер.

На тестовой установке с остановленным процессом проверить пересоздание только базы новостей вместе с её журналами. После входа под вторым аккаунтом и после отказа refresh убедиться, что старые данные недоступны, настройки устройства сохранены. Для отката также потребуется чистая установка, сохранность дорелизных данных не гарантируется. На обычном старте данные не сбрасываются.

## После переноса

Декларации основного кода, включая api и implementation. В таблице нет агрегирующих проектов Gradle, тестовых зависимостей и процессоров KSP.

| Модуль | Зависимости |
|---|---|
| :app | :data:game, :data:user, :data:news, :data:remote-ui, :domain:auth, :core:deeplink, :domain:notification, :core:uikit, :core:presentation, :core:domain, :core:remote-compose, :feature:auth, :feature:main, :data:auth, :data:notification |
| :data:game | :domain:game, :core:domain, :core:data, :core:network |
| :data:user | :core:image, :domain:user, :core:domain, :core:data, :core:network |
| :data:news | :core:image, :domain:news, :core:domain, :core:data, :core:network |
| :core:image | :core:domain |
| :data:remote-ui | :core:domain, :domain:remote-ui, :core:data, :core:network |
| :domain:remote-ui | :core:deeplink, :core:domain |
| :domain:news | :core:domain |
| :domain:game | :core:domain |
| :domain:auth | :domain:user, :core:domain |
| :domain:user | :core:domain |
| :domain:notification | :core:deeplink, :core:domain |
| :remote-ui:authoring | :domain:remote-ui, :core:deeplink, :core:uikit |
| :remote-ui:content | :remote-ui:authoring |
| :remote-ui:publisher | :remote-ui:content |
| :remote-ui:desktop | — |
| :remote-ui:registry | — |
| :remote-ui:prototype | :core:uikit, :remote-ui:content |
| :core:deeplink | — |
| :core:domain | — |
| :core:presentation | :core:deeplink, :core:domain |
| :core:remote-compose | :domain:remote-ui, :core:deeplink |
| :core:data | :core:domain |
| :core:network | — |
| :core:uikit | — |
| :feature:auth | :domain:auth, :core:domain, :core:presentation, :core:uikit |
| :feature:main | :domain:remote-ui, :domain:news, :domain:game, :domain:auth, :domain:user, :core:deeplink, :domain:notification, :core:domain, :core:presentation, :core:remote-compose, :core:uikit |
| :data:auth | :domain:auth, :domain:user, :core:domain, :core:data, :core:network |
| :data:notification | :core:deeplink, :domain:notification, :core:domain, :core:data, :core:network |

Число модулей с кодом выросло с 19 до 29.
Вынесено шесть предметных контрактов, появилось четыре новых реализации Data и общий код обработки изображений.
Старый общий модуль реализации удалён.
Среди предметных контрактов единственная связь проходит от auth к user.
Общие диплинки используют notification и remote-ui.
Приложение подключает шесть модулей Data.
Все десять интерфейсов имеют по одной привязке Hilt.
Для шести JAR Domain проверен байткод Java 11.
Для проверки границ служит задача checkModuleBoundaries, включённая в check.
Она проверяет также запрещённый пример подключения data:news из feature:main.
Проверено 34 Gradle-проекта с учётом пяти родительских и 12 путей зависимостей (compile и runtime, debug и release для обеих фич и плеера).

Для исходного состояния использован codebase-memory. После повторной индексации граф всё ещё показывал старый DataStoreNotificationRepository. Итоговый граф проверен по Gradle, скомпилированным классам и текущим привязкам Hilt.

## Хранилища и сценарии

| Владелец | Схема | Таблицы |
|---|---|---|
| game | [v1](data/game/schemas/ru.gohasoft.wanderingtable.data.game.local.db.GameDatabase/1.json) | games, game_events, game_event_scopes, history_pages, history_entries, history_players, history_members, table_schedule_windows, schedule_tables, schedule_reservations, history_tables, history_reservations |
| news | [v1](data/news/schemas/ru.gohasoft.wanderingtable.data.news.local.db.NewsDatabase/1.json) | news |
| notification | [v1](data/notification/schemas/ru.gohasoft.wanderingtable.data.notification.local.NotificationDatabase/1.json) | notifications |
| remote-ui | [v1](data/remote-ui/schemas/ru.gohasoft.wanderingtable.data.remoteui.local.db.RemoteUiDatabase/1.json) | remote_ui |
| user | [v1](data/user/schemas/ru.gohasoft.wanderingtable.data.user.local.db.UserDatabase/1.json) | profile, profile_roles, favorite_games |

Сессия остаётся в auth_tokens.
Шифрование токенов сохранено.
ID, имя, почта и множество ролей записываются одним edit.
В notification_settings хранятся четыре флага и два множества идентификаторов.
Входящие пуши по-прежнему поддерживают явную ссылку и прежние поля noteId или eventId.

| До переноса | Проверка после переноса |
|---|---|
| MainMappersTest | GameMappersTest и UserMappersTest, включая неизвестные enum, персональные аватары и страницы истории |
| GameHistoryPaginationTest и GameHistoryCacheTest | data:game, запрос FINISHED, страницы на диске, офлайн-чтение и очистка |
| NewsPaginationTest, NewsFeedTest и NewsImageTest | data:news, пагинация, пересечения страниц, поиск, обложки и повторное открытие v1 с ID документов и без них. Тест миграции удалён. Преобразование JPEG проверяет core:image |
| NotificationLinkTest | Проверки ссылок и маппинга. Вместо чтения старого JSON проверяются порядок доставки, чтение из Room, очистка ленты и сохранение настроек |
| DataStoreTokenProviderTest и TokenBackedAuthRepositoryTest | Шифрование через тестовый шифр, восстановление сессии, очистка при выходе, неполные данные и замена ролей |
| RemoteUiDocumentDownloadTest и RemoteUiCacheTest | data:remote-ui, ETag, ограничение загрузки, изоляция вариантов, запоздалая запись и повторное открытие |
| RemoteUiActionsTest | Остаётся с плеером. Отдельный тест в domain:remote-ui проверяет действия без Android |
| Дополнительные проверки | Отмена транзакции профиля, дочерние записи и порядок игр, пустые окна и страницы, фильтрация бронирований, независимость расписания от каталога |

## Прогоны Gradle

Windows, JDK 17.
Команды запускались из корня через java -jar gradle/wrapper/gradle-wrapper.jar -p .
с --continue и --console=plain.
Для этапов 0 и 1 использовались 3 и 2 рабочих процесса, далее один.
По умолчанию использовался локальный кеш зависимостей.
Первый автономный запуск с прототипом остановился на зависимостях Lint.
Повторный запуск с доступом к репозиториям и --no-configuration-cache прошёл.

На базе 8e1134f выполнены :app:assembleDebug и test. Прошло 300 JVM-тестов. Дополнительная сборка всех исходных тестовых APK прервана после этих проверок. Исходных прогонов инструментальных тестов на устройстве не было.

| Этап | Задачи Gradle | Результат |
|---|---|---|
| 1 | :domain:notification:test :data:notification:testDebugUnitTest :feature:main:testDebugUnitTest :app:testDebugUnitTest :app:assembleDebug :data:notification:assembleDebugAndroidTest | Успешно, 11m 27s |
| 2 | :domain:auth:test :domain:user:test :data:auth:testDebugUnitTest :data:main:testDebugUnitTest :feature:auth:testDebugUnitTest :feature:main:testDebugUnitTest :app:testDebugUnitTest :app:assembleDebug | Успешно, 9m 18s |
| 3 | test :app:assembleDebug :remote-ui:prototype:assembleDebug | Успешно, 11m 17s |
| 4 | :core:remote-compose:testDebugUnitTest :data:remote-ui:testDebugUnitTest :data:remote-ui:assembleDebugAndroidTest :feature:main:testDebugUnitTest :remote-ui:publisher:testDebugUnitTest :remote-ui:prototype:testDebugUnitTest :app:assembleDebug :domain:remote-ui:test | Успешно, 9m 44s |
| 5 | :core:image:testDebugUnitTest :core:image:assembleDebugAndroidTest :core:network:testDebugUnitTest :data:main:testDebugUnitTest :app:assembleDebug | Успешно, 5m 44s |
| 6 | :data:news:testDebugUnitTest :data:news:assembleDebugAndroidTest :data:user:testDebugUnitTest :data:user:assembleDebugAndroidTest :data:game:testDebugUnitTest :data:game:assembleDebugAndroidTest :app:testDebugUnitTest :feature:main:testDebugUnitTest :app:assembleDebug | Успешно, 8m 31s |
| 7 | :checkModuleBoundaries test :app:assembleDebug :app:assembleDebugAndroidTest :feature:main:assembleDebugAndroidTest :remote-ui:prototype:assembleDebugAndroidTest :remote-ui:authoring:assembleDebug :remote-ui:publisher:assembleDebug :remote-ui:content:assembleDebug :remote-ui:prototype:assembleDebug :remote-ui:registry:assemble :remote-ui:desktop:assemble --no-configuration-cache :data:notification:assembleDebugAndroidTest :data:game:assembleDebugAndroidTest :data:news:assembleDebugAndroidTest :data:user:assembleDebugAndroidTest :data:remote-ui:assembleDebugAndroidTest :core:image:assembleDebugAndroidTest | Успешно, 7m 14s |
| 7, повтор | :check test :app:assembleDebug :data:notification:assembleDebugAndroidTest :feature:main:assembleDebugAndroidTest :remote-ui:prototype:assembleDebugAndroidTest | Успешно, 5m 56s |

### Итоговые JVM-тесты

| Модуль | Тестов | Ошибок и падений | Пропущено |
|---|---:|---:|---:|
| app | 18 | 0 | 0 |
| data/game | 13 | 0 | 0 |
| data/user | 3 | 0 | 0 |
| data/news | 8 | 0 | 0 |
| data/remote-ui | 3 | 0 | 0 |
| domain/remote-ui | 1 | 0 | 0 |
| remote-ui/publisher | 26 | 0 | 0 |
| remote-ui/desktop | 1 | 0 | 0 |
| remote-ui/prototype | 2 | 0 | 0 |
| core/presentation | 4 | 0 | 0 |
| core/remote-compose | 3 | 0 | 0 |
| core/network | 3 | 0 | 0 |
| feature/auth | 29 | 0 | 0 |
| feature/main | 158 | 0 | 0 |
| data/auth | 19 | 0 | 0 |
| data/notification | 10 | 0 | 0 |
| Всего | 301 | 0 | 0 |

### Инструментальные тесты

По согласованию использован только Pixel 7 и тестовые APK библиотек. Для каждого APK из build/outputs/apk/androidTest/debug выполнены следующие команды с явным выбором устройства.

~~~text
adb -s <Pixel7> install -r -t <library-test.apk>
adb -s <Pixel7> shell am instrument -w <testApplicationId>/androidx.test.runner.AndroidJUnitRunner
~~~

| Пакет тестов библиотеки | Результат |
|---|---|
| data.notification | 1 |
| data.remoteui | 5 |
| core.image | 1 |
| data.game | 3 |
| data.news | 5 |
| data.user | 1 |
| feature.main | 22 |
| remoteui.prototype | 17 |
| Всего | 55 |

Прототип и экспорт проверяют варианты en и ru, светлую и тёмную темы.
При первом запуске прототипа 16 из 17 проверок прошли.
В исходной ревизии TournamentPlayerTest ожидал телефон, отличный от ORGANIZER_PHONE в SummerTournament.kt.
Обновлено только тестовое ожидание.
В таблице приведён результат повторного запуска.
Публикация на сервер не выполнялась.
Приложение на телефоне не обновлялось, его данные не очищались.
Полный сценарий чистой установки, входа под двумя реальными аккаунтами, доставки FCM и перезапуска всего приложения без сети не выполнялся.
Проверки отдельных Room-хранилищ не подтверждают одновременную работу всех пяти файлов в установленном приложении.
На компьютере из экспортированных схем созданы пять файлов SQLite с тестовыми записями.
Пересоздан только файл новостей, снимки остальных четырёх открытых баз совпали.
В этом эксперименте не участвовали Android DataStore и сессия приложения.

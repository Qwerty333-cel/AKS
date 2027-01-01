# Кампус

Учёт студентов и учебных групп в деканате. Группу можно удалить, только когда из неё переведены или отчислены все студенты. При первом запуске в базе H2 создаются 5 групп и 18 студентов.

| Работа | Реализация | Отчёт |
| --- | --- | --- |
| 1. Jakarta EE | JPA, сессионный EJB и JAX-RS в `jakarta` | [PDF](reports/PDF/Lab_01_JakartaEE.pdf) · [Word](reports/Word/Lab_01_JakartaEE.docx) |
| 2. Spring | Spring MVC, транзакции и Hibernate в `spring` | [PDF](reports/PDF/Lab_02_Spring.pdf) · [Word](reports/Word/Lab_02_Spring.docx) |
| 3. REST | CampusController, XmlView и [catalog.xsl](core/src/main/resources/static/catalog.xsl) | [PDF](reports/PDF/Lab_03_REST.pdf) · [Word](reports/Word/Lab_03_REST.docx) |
| 4. JMS | Artemis, EventDelivery, журнал и уведомления | [PDF](reports/PDF/Lab_04_JMS.pdf) · [Word](reports/Word/Lab_04_JMS.docx) |

Общие сущности, правила перевода и удаления, [SQL-скрипты](core/src/main/resources/db) и [интерфейс](core/src/main/resources/static) находятся в модуле `core`. Обе сборки используют собственные базы данных.

## Сборка и запуск

Нужны JDK 17 или 21, Maven 3.9 и доступ к Maven Central при первой сборке. В корне проекта выполните

```sh
mvn clean verify
java -jar spring/target/campus.jar
```

После сборки также работают `start.bat` в Windows и `sh start.sh` в Linux и macOS. В архиве с готовыми сборками скрипты запускают `campus.jar` из корня. При наличии обоих файлов приоритет у `spring/target/campus.jar`.

Откройте [127.0.0.1:8090](http://127.0.0.1:8090/). Сменить порт можно аргументом `--server.port=8095`. Для остановки нажмите Ctrl+C. Файлы H2 находятся в каталоге `data` относительно рабочей директории. Для резервного копирования сначала остановите приложение.

![Список студентов](interface.png)

Приложение рассчитано на локальную работу с учебными данными. Авторизации нет. В журнале хранятся в том числе снимки удалённых записей.

## Jakarta EE

Сборка создаёт `jakarta/target/campus-ee.war`. Для Payara Micro поместите [payara-micro-6.2025.6.jar](https://repo.maven.apache.org/maven2/fish/payara/extras/payara-micro/6.2025.6/payara-micro-6.2025.6.jar) в корень проекта и запустите

```sh
java -jar payara-micro-6.2025.6.jar --nocluster --port 9091 --deploy jakarta/target/campus-ee.war
```

Адрес приложения на Payara — [127.0.0.1:9091/campus-ee/](http://127.0.0.1:9091/campus-ee/). Используется временная H2 через `java:comp/DefaultDataSource`. События выводятся в журнал сервера. Для XML, журнала в БД и почты запустите Spring.

### WildFly

В командах для Bash переменная `WILDFLY_HOME` указывает на каталог WildFly 35.0.1.Final. Создайте пользователя управления через `bin/add-user.sh` (Management User). Для профиля JMS добавьте отдельного пользователя приложения (Application User) с группой `guest`. Запустите сервер с локальными настройками сети.

```sh
"$WILDFLY_HOME/bin/standalone.sh" -c standalone-full.xml -Djboss.socket.binding.port-offset=100
```

В другом терминале из корня проекта скопируйте WAR в каталог развёртывания.

```sh
cp jakarta/target/campus-ee.war "$WILDFLY_HOME/standalone/deployments/"
```

[Консоль управления](http://127.0.0.1:10090/console/) показывает статус WAR в разделе Deployments. Приложение доступно на [127.0.0.1:8180/campus-ee/](http://127.0.0.1:8180/campus-ee/).

## REST

В Spring префикс API — `/api`, в Jakarta EE — `/campus-ee/api`.

| Ресурс | Методы |
| --- | --- |
| `/groups`, `/students` | GET для списка и POST для создания |
| `/groups/{id}`, `/students/{id}` | GET для чтения, PUT для замены и DELETE для удаления |
| `/students?groupId=2` | GET для состава группы в Spring |
| `/audit`, `/notices` | GET для журнала и уведомлений в Spring |

Spring принимает JSON и XML. Заголовок `Content-Type` задаёт формат тела запроса, `Accept` или параметр `format` задаёт формат ответа. По умолчанию используется JSON.

```sh
curl http://127.0.0.1:8090/api/groups
curl -H 'Accept: application/xml' http://127.0.0.1:8090/api/students/1
curl -H 'Content-Type: application/xml' -H 'Accept: application/json' -d '<Student><name>Иванов Никита</name><age>19</age><email>nikita@example.org</email><groupId>2</groupId><funding>BUDGET</funding></Student>' http://127.0.0.1:8090/api/students
```

В браузерах с поддержкой XSLT [карточка студента](http://127.0.0.1:8090/api/students/1?format=xml) содержит ссылку на группу, из которой можно открыть список студентов. Остальные браузеры могут показывать исходный XML.

## JMS и почта

По умолчанию Spring запускает встроенный Artemis. Для работы с очередями WildFly выполните один раз на чистой конфигурации запущенного сервера следующую команду. Скрипт добавляет две очереди и порт 61616, затем перезагружает сервер.

```sh
"$WILDFLY_HOME/bin/jboss-cli.sh" -c --controller=127.0.0.1:10090 --file=config/wildfly.cli
```

После перезагрузки задайте в окружении `CAMPUS_JMS_USER` и `CAMPUS_JMS_PASSWORD` для пользователя приложения. Запустите Spring с профилем `wildfly`.

```sh
java -jar spring/target/campus.jar --spring.profiles.active=wildfly
```

Изменение данных и запись события в `outbox` выполняются в одной транзакции. Слушатель `campus.audit` записывает все изменения в `audit_log`. Слушатель `campus.mail` создаёт уведомления в `notices` только при удалении. Если нужные записи не появились, публикатор повторяет отправку через 10 секунд. Обработчики проверяют идентификатор события перед вставкой.

По умолчанию уведомления сохраняются без отправки. Для проверки с локальным SMTP-приёмником на порту 1025 добавьте к команде запуска Spring следующие аргументы.

```sh
--spring.mail.host=127.0.0.1 --spring.mail.port=1025 --campus.mail.to=dean@example.org
```

Получателей можно перечислить через запятую. Настройки действуют для новых удалений. Ошибка SMTP переводит уведомление в статус ERROR без автоматического повтора.

## Тесты

`mvn clean verify` проверяет транзакции, обработку событий и API на временной базе. Для проверки работающего приложения нужен Python 3. Выполняйте соответствующую команду на тестовой базе с исходными группами и отключённой внешней почтой.

```sh
python3 checks/smoke.py
python3 checks/smoke.py http://127.0.0.1:9091/campus-ee
python3 checks/smoke.py http://127.0.0.1:8180/campus-ee
```

Сценарий создаёт и редактирует группу, проверяет ограничения, переводит студента и удаляет тестовые записи. В Spring он также проверяет XML, шесть изменений и два уведомления. Журнал и уведомления сохраняются.

[Лицензия шрифта Manrope](core/src/main/resources/static/OFL.txt)

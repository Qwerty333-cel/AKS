INSERT INTO study_groups(id,code,program,course,curator)
SELECT * FROM (VALUES
(1,'ИВТ-31','Информатика и вычислительная техника',3,'Ольга Соколова'),
(2,'ПИ-21','Программная инженерия',2,'Михаил Воробьёв'),
(3,'ИС-11','Информационные системы и технологии',1,'Елена Андреева'),
(4,'ИБ-41','Информационная безопасность',4,'Николай Иванов'),
(5,'ПМИ-32','Прикладная математика и информатика',3,'Алина Крылова')
) AS initial_groups WHERE NOT EXISTS (SELECT 1 FROM seed_marker);

INSERT INTO students(id,name,email,group_id,age,funding)
SELECT * FROM (VALUES
(1,'Алексеева Мария','alekseeva@example.org',2,19,'BUDGET'),
(2,'Белов Артём','belov@example.org',1,20,'CONTRACT'),
(3,'Васильева Анна','vasileva@example.org',3,18,'BUDGET'),
(4,'Громов Даниил','gromov@example.org',4,22,'BUDGET'),
(5,'Данилова Софья','danilova@example.org',5,21,'CONTRACT'),
(6,'Егоров Максим','egorov@example.org',1,20,'BUDGET'),
(7,'Жукова Полина','zhukova@example.org',3,18,'BUDGET'),
(8,'Зайцев Илья','zaitsev@example.org',2,20,'CONTRACT'),
(9,'Иванова Дарья','ivanova@example.org',2,19,'BUDGET'),
(10,'Кузнецов Алексей','kuznetsov@example.org',4,21,'CONTRACT'),
(11,'Лебедева Ксения','lebedeva@example.org',4,22,'BUDGET'),
(12,'Морозов Андрей','morozov@example.org',5,20,'BUDGET'),
(13,'Николаева Яна','nikolaeva@example.org',1,21,'BUDGET'),
(14,'Орлов Роман','orlov@example.org',3,18,'CONTRACT'),
(15,'Петрова Екатерина','petrova@example.org',1,20,'BUDGET'),
(16,'Рыбаков Олег','rybakov@example.org',2,19,'BUDGET'),
(17,'Смирнова Вера','smirnova@example.org',5,20,'CONTRACT'),
(18,'Фёдоров Матвей','fedorov@example.org',4,21,'BUDGET')
) AS initial_students WHERE NOT EXISTS (SELECT 1 FROM seed_marker);
INSERT INTO seed_marker SELECT 1 WHERE NOT EXISTS (SELECT 1 FROM seed_marker);

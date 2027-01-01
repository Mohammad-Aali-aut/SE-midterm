# سامانهٔ مدیریت کارهای روزانه (To-Do List)

پروژه‌ی میان‌ترم عملی فردی درس **اصول طراحی نرم‌افزار** — دانشکدهٔ ریاضی و علوم کامپیوتر دانشگاه صنعتی امیرکبیر.

- **دانشجو:** محمد عالی (40213307)
- **زبان و نسخه:** Java 21 (بدون وابستگی بیرونی)
- **معماری نهایی:** Layered Architecture + اصول SOLID با ذخیره‌سازی In-Memory

## راهنمای اجرا

### پیش‌نیاز
- نصب بودن **JDK 21** (یا بالاتر)

### کامپایل و اجرای برنامه (Linux / macOS)
```bash
mkdir -p out
javac -encoding UTF-8 -d out $(find src/main/java -name "*.java")
java -Dfile.encoding=UTF-8 -cp out com.todo.Main
```

### کامپایل و اجرای برنامه (Windows PowerShell)
```powershell
mkdir out -Force
$files = Get-ChildItem -Recurse -Path src/main/java -Filter *.java | ForEach-Object { $_.FullName }
javac -encoding UTF-8 -d out $files
java -Dfile.encoding=UTF-8 -cp out com.todo.Main
```

### اجرای آزمون‌های رفتاری و قرارداد Repository
```bash
mkdir -p out
javac -encoding UTF-8 -d out $(find src/main/java src/test/java -name "*.java")
java -Dfile.encoding=UTF-8 -cp out com.todo.BehaviorVerificationTest
java -Dfile.encoding=UTF-8 -cp out com.todo.RepositoryContractTest
```

## ساختار پروژه

```text
SE-midterm/
├── src/
│   ├── main/java/com/todo/
│   │   ├── Main.java                       # نقطهٔ ورود برنامه
│   │   ├── config/
│   │   │   └── AppConfig.java              # Composition Root و تزریق وابستگی‌ها
│   │   ├── cli/                            # Presentation Layer
│   │   │   ├── InputReader.java            # واسط خواندن ورودی (ISP)
│   │   │   ├── OutputWriter.java           # واسط چاپ خروجی (ISP)
│   │   │   ├── ConsoleIO.java
│   │   │   ├── MainMenuCli.java
│   │   │   ├── AuthCli.java                # US 1–3
│   │   │   ├── TaskListCli.java            # US 4–6
│   │   │   └── TaskCli.java                # US 7–12
│   │   ├── service/                        # Application Layer
│   │   │   ├── AuthService.java
│   │   │   ├── TaskListService.java
│   │   │   ├── TaskService.java
│   │   │   ├── PasswordHasher.java         # DIP / OCP
│   │   │   ├── Sha256PasswordHasher.java
│   │   │   ├── DateProvider.java           # DIP / OCP
│   │   │   ├── SystemDateProvider.java
│   │   │   ├── SessionReader.java          # ISP
│   │   │   ├── SessionWriter.java          # ISP
│   │   │   └── InMemorySessionManager.java
│   │   ├── model/                          # Domain Layer (Entities & Value Objects)
│   │   │   ├── User.java
│   │   │   ├── TaskList.java
│   │   │   ├── Task.java
│   │   │   ├── Username.java
│   │   │   ├── PasswordHash.java
│   │   │   ├── ListName.java
│   │   │   ├── TaskTitle.java
│   │   │   ├── DueDate.java
│   │   │   ├── Priority.java
│   │   │   └── TaskStatus.java
│   │   ├── exception/                      # استثناهای دامنه و خطای دسترسی داده
│   │   │   ├── DomainException.java
│   │   │   ├── ValidationException.java
│   │   │   ├── AuthenticationException.java
│   │   │   ├── NotFoundException.java
│   │   │   ├── BusinessRuleException.java
│   │   │   └── DataAccessException.java
│   │   └── repository/                     # Data Access Layer (قراردادها و پیاده‌سازی)
│   │       ├── UserRepository.java
│   │       ├── TaskListRepository.java
│   │       ├── TaskRepository.java
│   │       └── memory/
│   │           ├── InMemoryUserRepository.java
│   │           ├── InMemoryTaskListRepository.java
│   │           └── InMemoryTaskRepository.java
│   └── test/java/com/todo/
│       ├── BehaviorVerificationTest.java   # بررسی رفتاری هر ۱۲ داستان کاربری (۶۲ تست)
│       └── RepositoryContractTest.java     # آزمون قرارداد مخزن‌ها و LSP (۲۳ تست)
├── diagrams/
│   ├── domain/                             # Domain Stories (.egon / .svg) و Domain Model (.puml / .svg)
│   └── uml/                                # نمودارهای UML نهایی (.puml / .svg)
├── report/
│   └── report.pdf                          # گزارش نهایی پروژه
├── .gitignore
└── README.md
```

## مستندات و نمودارها
- **گزارش نهایی PDF:** [`report/report.pdf`](report/report.pdf)
- **طراحی دامنه:** پوشهٔ [`diagrams/domain/`](diagrams/domain/) شامل ۶ فایل Domain Story (مسیرهای اصلی و جایگزین جداگانه با قالب `.egon` و `.svg`) و فایل `domain-model.puml`
- **نمودارهای UML:** پوشهٔ [`diagrams/uml/`](diagrams/uml/) شامل فایل‌های اصلی `.puml` و خروجی `.svg` برای Class، Object، Activity، Component، Deployment و Sequence Diagram

package com.todo;

import com.todo.cli.MainMenuCli;
import com.todo.config.AppConfig;
import com.todo.exception.NotFoundException;
import com.todo.model.Priority;
import com.todo.model.Task;
import com.todo.model.TaskList;
import com.todo.model.TaskStatus;
import com.todo.model.User;
import com.todo.repository.TaskListRepository;
import com.todo.repository.TaskRepository;
import com.todo.repository.UserRepository;
import com.todo.repository.memory.InMemoryTaskListRepository;
import com.todo.repository.memory.InMemoryTaskRepository;
import com.todo.repository.memory.InMemoryUserRepository;
import com.todo.service.AuthService;
import com.todo.service.DateProvider;
import com.todo.service.InMemorySessionManager;
import com.todo.service.PasswordHasher;
import com.todo.service.Sha256PasswordHasher;
import com.todo.service.TaskListService;
import com.todo.service.TaskListService.TaskListSummary;
import com.todo.service.TaskService;
import com.todo.service.TaskService.DueDateAction;
import com.todo.service.TaskService.OverdueTaskItem;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

public class BehaviorVerificationTest {
    private static int passed = 0;
    private static int failed = 0;

    static class FixedDateProvider implements DateProvider {
        private LocalDate today;

        FixedDateProvider(LocalDate today) {
            this.today = today;
        }

        void setToday(LocalDate today) {
            this.today = today;
        }

        @Override
        public LocalDate today() {
            return today;
        }
    }

    static class TestContext {
        final UserRepository userRepo = new InMemoryUserRepository();
        final TaskListRepository listRepo = new InMemoryTaskListRepository();
        final TaskRepository taskRepo = new InMemoryTaskRepository();
        final PasswordHasher hasher = new Sha256PasswordHasher();
        final InMemorySessionManager session = new InMemorySessionManager();
        final FixedDateProvider dateProvider = new FixedDateProvider(LocalDate.of(2027, 1, 1));
        final AuthService auth = new AuthService(userRepo, hasher, session, session);
        final TaskListService listService = new TaskListService(listRepo, taskRepo, session);
        final TaskService taskService = new TaskService(listRepo, taskRepo, session, dateProvider);
    }

    public static void main(String[] args) {
        testUS1_Register();
        testUS2_Login();
        testUS3_LogoutAndAuthGuard();
        testUS4_CreateList();
        testUS5_ViewLists();
        testUS6_DeleteList();
        testUS7_AddTask();
        testUS8_ViewTasks();
        testUS9_EditTask();
        testUS10_ChangeStatus();
        testUS11_DeleteTaskAndCliConfirmation();
        testUS12_OverdueTasks();
        testOwnershipIsolation();

        System.out.println("========================================");
        System.out.println("TOTAL PASSED: " + passed + " | FAILED: " + failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void testUS1_Register() {
        TestContext ctx = new TestContext();

        User u1 = ctx.auth.register("  ali  ", "pass1234");
        check("US1: trims username", "ali".equals(u1.getUsername().getValue()));
        check("US1: password stored as hash, not plaintext", !u1.getPasswordHash().getValue().contains("pass1234"));

        checkThrows("US1: duplicate trimmed username rejected", () -> ctx.auth.register("ali", "another99"));
        checkThrows("US1: empty username rejected", () -> ctx.auth.register("   ", "pass1234"));
        checkThrows("US1: short password (<8) rejected", () -> ctx.auth.register("reza", "1234567"));
        check("US1: failed signups do not add users", ctx.userRepo.findById(2L).isEmpty());
    }

    private static void testUS2_Login() {
        TestContext ctx = new TestContext();
        ctx.auth.register("ali", "secret123");

        checkThrows("US2: wrong password rejected", () -> ctx.auth.login("ali", "wrongpass"));
        check("US2: remains guest on failed login", !ctx.auth.isLoggedIn());

        checkThrows("US2: unknown user rejected", () -> ctx.auth.login("ghost", "secret123"));
        check("US2: still guest", !ctx.auth.isLoggedIn());

        User logged = ctx.auth.login("  ali ", "secret123");
        check("US2: valid login succeeds", ctx.auth.isLoggedIn() && logged.getUsername().getValue().equals("ali"));
    }

    private static void testUS3_LogoutAndAuthGuard() {
        TestContext ctx = new TestContext();

        ctx.auth.register("ali", "secret123");
        ctx.auth.login("ali", "secret123");
        ctx.auth.logout();

        check("US3: logged out", !ctx.auth.isLoggedIn());
        checkThrows("US3: US4 blocked after logout", () -> ctx.listService.createList("Work"));
        checkThrows("US3: US5 blocked after logout", ctx.listService::getUserLists);
        checkThrows("US3: US12 blocked after logout", ctx.taskService::getOverdueTasks);
    }

    private static void testUS4_CreateList() {
        TestContext ctx = new TestContext();

        ctx.auth.register("ali", "secret123");
        ctx.auth.register("sara", "secret123");
        ctx.auth.login("ali", "secret123");

        TaskList l1 = ctx.listService.createList("  دانشگاه  ");
        check("US4: trimmed list name saved", "دانشگاه".equals(l1.getName().getValue()));
        checkThrows("US4: duplicate list name for same user rejected", () -> ctx.listService.createList("دانشگاه"));
        checkThrows("US4: empty list name rejected", () -> ctx.listService.createList("   "));
        checkThrows("US4: >40 chars list name rejected", () -> ctx.listService.createList("a".repeat(41)));

        ctx.auth.logout();
        ctx.auth.login("sara", "secret123");
        TaskList saraList = ctx.listService.createList("دانشگاه");
        check("US4: another user can reuse same list name", saraList.getName().getValue().equals("دانشگاه"));
    }

    private static void testUS5_ViewLists() {
        TestContext ctx = new TestContext();

        ctx.auth.register("ali", "secret123");
        ctx.auth.login("ali", "secret123");
        check("US5: no lists initially", ctx.listService.getUserLists().isEmpty());

        TaskList emptyList = ctx.listService.createList("خالی");
        TaskList workList = ctx.listService.createList("کار");
        Task t1 = ctx.taskService.addTask(workList.getId(), "گزارش", Priority.HIGH, "2027-01-10");
        ctx.taskService.addTask(workList.getId(), "ایمیل", Priority.LOW, "");
        ctx.taskService.changeTaskStatus(t1.getId(), TaskStatus.DONE);

        List<TaskListSummary> summaries = ctx.listService.getUserLists();
        check("US5: returns 2 lists", summaries.size() == 2);
        check("US5: empty list shows 0 remaining",
                summaries.get(0).id() == emptyList.getId() && summaries.get(0).incompleteCount() == 0);
        check("US5: work list counts only incomplete tasks (1)",
                summaries.get(1).id() == workList.getId() && summaries.get(1).incompleteCount() == 1);
    }

    private static void testUS6_DeleteList() {
        TestContext ctx = new TestContext();

        ctx.auth.register("ali", "secret123");
        ctx.auth.login("ali", "secret123");

        TaskList l1 = ctx.listService.createList("موقت");
        TaskList l2 = ctx.listService.createList("دارای کار انجام‌شده");
        Task doneTask = ctx.taskService.addTask(l2.getId(), "تمرین", Priority.MEDIUM, null);
        ctx.taskService.changeTaskStatus(doneTask.getId(), TaskStatus.DONE);

        ctx.listService.deleteList(l1.getId());
        check("US6: empty list deleted", ctx.listRepo.findById(l1.getId()).isEmpty());

        checkThrows("US6: list with only completed task cannot be deleted", () -> ctx.listService.deleteList(l2.getId()));
        check("US6: rejected delete leaves list intact", ctx.listRepo.findById(l2.getId()).isPresent());
    }

    private static void testUS7_AddTask() {
        TestContext ctx = new TestContext();

        ctx.auth.register("ali", "secret123");
        ctx.auth.login("ali", "secret123");
        TaskList l = ctx.listService.createList("درس");

        Task t1 = ctx.taskService.addTask(l.getId(), "  مطالعه  ", Priority.HIGH, "2027-01-01");
        Task t2 = ctx.taskService.addTask(l.getId(), "مطالعه", Priority.LOW, "");
        check("US7: trimmed title & today due date allowed",
                t1.getTitle().getValue().equals("مطالعه")
                        && t1.getDueDate().isPresent()
                        && LocalDate.of(2027, 1, 1).equals(t1.getDueDate().get().getDate()));
        check("US7: duplicate title allowed with unique id",
                t2.getTitle().getValue().equals("مطالعه") && t2.getId() != t1.getId());
        check("US7: optional due date empty & initial status PENDING",
                t2.getDueDate().isEmpty() && t2.getStatus() == TaskStatus.PENDING);

        checkThrows("US7: empty title rejected", () -> ctx.taskService.addTask(l.getId(), "   ", Priority.LOW, null));
        checkThrows("US7: >80 char title rejected", () -> ctx.taskService.addTask(l.getId(), "x".repeat(81), Priority.LOW, null));
        checkThrows("US7: past due date rejected", () -> ctx.taskService.addTask(l.getId(), "تست", Priority.LOW, "2026-12-31"));
        checkThrows("US7: invalid calendar date 2027-02-30 rejected", () -> ctx.taskService.addTask(l.getId(), "تست", Priority.LOW, "2027-02-30"));
        check("US7: invalid adds do not pollute tasks", ctx.taskRepo.countByListId(l.getId()) == 2);
    }

    private static void testUS8_ViewTasks() {
        String script = String.join("\n",
                "1", "ali", "secret123",
                "2", "ali", "secret123",
                "1", "شخصی",
                "5", "1",
                "4", "1", "خرید نان", "2", "",
                "5", "1",
                "0"
        ) + "\n";

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        MainMenuCli cli = AppConfig.createApp(
                new ByteArrayInputStream(script.getBytes(StandardCharsets.UTF_8)),
                new PrintStream(baos, true, StandardCharsets.UTF_8),
                new FixedDateProvider(LocalDate.of(2027, 1, 1))
        );
        cli.start();
        String output = baos.toString(StandardCharsets.UTF_8);

        check("US8: empty list displays message", output.contains("این فهرست خالی است."));
        check("US8: task without due date displays «بدون مهلت»", output.contains("بدون مهلت"));
        check("US8: task shows title, priority, status",
                output.contains("خرید نان") && output.contains("متوسط") && output.contains("انجام‌نشده"));
    }

    private static void testUS9_EditTask() {
        TestContext ctx = new TestContext();

        ctx.auth.register("ali", "secret123");
        ctx.auth.login("ali", "secret123");
        TaskList l = ctx.listService.createList("پروژه");
        Task t = ctx.taskService.addTask(l.getId(), "عنوان قدیم", Priority.LOW, "2027-01-10");

        checkThrows("US9: invalid due date rejects entire edit atomically",
                () -> ctx.taskService.editTask(t.getId(), "عنوان جدید", Priority.HIGH, DueDateAction.SET, "2026-01-01"));
        check("US9: title unchanged after failed edit", t.getTitle().getValue().equals("عنوان قدیم"));
        check("US9: priority unchanged after failed edit", t.getPriority() == Priority.LOW);
        check("US9: dueDate unchanged after failed edit",
                t.getDueDate().isPresent() && LocalDate.of(2027, 1, 10).equals(t.getDueDate().get().getDate()));

        ctx.taskService.editTask(t.getId(), "عنوان جدید", Priority.HIGH, DueDateAction.CLEAR, null);
        check("US9: valid edit updates title, priority and removes dueDate",
                t.getTitle().getValue().equals("عنوان جدید")
                        && t.getPriority() == Priority.HIGH
                        && t.getDueDate().isEmpty());

        ctx.taskService.changeTaskStatus(t.getId(), TaskStatus.DONE);
        checkThrows("US9: completed task cannot be edited",
                () -> ctx.taskService.editTask(t.getId(), "تغییر", null, DueDateAction.KEEP, null));
        check("US9: completed task remains unchanged", t.getTitle().getValue().equals("عنوان جدید"));
    }

    private static void testUS10_ChangeStatus() {
        TestContext ctx = new TestContext();

        ctx.auth.register("ali", "secret123");
        ctx.auth.login("ali", "secret123");
        TaskList l = ctx.listService.createList("کارها");
        Task t = ctx.taskService.addTask(l.getId(), "تست", Priority.MEDIUM, null);

        checkThrows("US10: setting already PENDING rejected", () -> ctx.taskService.changeTaskStatus(t.getId(), TaskStatus.PENDING));

        ctx.taskService.changeTaskStatus(t.getId(), TaskStatus.DONE);
        check("US10: marked DONE updates US5 count to 0", ctx.listService.getUserLists().get(0).incompleteCount() == 0);
        checkThrows("US10: setting already DONE rejected", () -> ctx.taskService.changeTaskStatus(t.getId(), TaskStatus.DONE));

        ctx.taskService.changeTaskStatus(t.getId(), TaskStatus.PENDING);
        check("US10: reverted to PENDING updates US5 count to 1", ctx.listService.getUserLists().get(0).incompleteCount() == 1);
    }

    private static void testUS11_DeleteTaskAndCliConfirmation() {
        String script = String.join("\n",
                "1", "ali", "secret123",
                "2", "ali", "secret123",
                "1", "کار",
                "4", "1", "کار اول", "1", "",
                "4", "1", "کار دوم", "3", "",
                "7", "2", "1",
                "8", "1", "n",
                "8", "1", "y",
                "8", "2", "بله",
                "5", "1",
                "0"
        ) + "\n";

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        MainMenuCli cli = AppConfig.createApp(
                new ByteArrayInputStream(script.getBytes(StandardCharsets.UTF_8)),
                new PrintStream(baos, true, StandardCharsets.UTF_8),
                new FixedDateProvider(LocalDate.of(2027, 1, 1))
        );
        cli.start();
        String output = baos.toString(StandardCharsets.UTF_8);

        check("US11: cancel confirmation preserves task", output.contains("حذف کار لغو شد."));
        check("US11: confirmed deletion deletes both pending and done tasks", output.contains("این فهرست خالی است."));
    }

    private static void testUS12_OverdueTasks() {
        TestContext ctx = new TestContext();

        ctx.auth.register("ali", "secret123");
        ctx.auth.login("ali", "secret123");
        TaskList l1 = ctx.listService.createList("دانشگاه");
        TaskList l2 = ctx.listService.createList("خانه");

        Task t1 = ctx.taskService.addTask(l1.getId(), "کار مهلت ۳ ژانویه", Priority.HIGH, "2027-01-03");
        Task t2 = ctx.taskService.addTask(l2.getId(), "کار مهلت ۱ ژانویه (id=2)", Priority.LOW, "2027-01-01");
        Task t3 = ctx.taskService.addTask(l1.getId(), "کار مهلت ۱ ژانویه (id=3)", Priority.MEDIUM, "2027-01-01");
        Task t4 = ctx.taskService.addTask(l1.getId(), "کار انجام‌شده مهلت ۱ ژانویه", Priority.HIGH, "2027-01-01");
        ctx.taskService.changeTaskStatus(t4.getId(), TaskStatus.DONE);
        ctx.taskService.addTask(l2.getId(), "کار مهلت امروز ۵ ژانویه", Priority.LOW, "2027-01-05");
        ctx.taskService.addTask(l2.getId(), "کار بدون مهلت", Priority.LOW, "");

        ctx.dateProvider.setToday(LocalDate.of(2027, 1, 5));

        List<OverdueTaskItem> overdue = ctx.taskService.getOverdueTasks();
        check("US12: returns exactly 3 pending overdue tasks", overdue.size() == 3);
        check("US12: sorted oldest due date first, then ascending id",
                overdue.get(0).task().getId() == t2.getId()
                        && overdue.get(1).task().getId() == t3.getId()
                        && overdue.get(2).task().getId() == t1.getId());
        check("US12: includes parent list names",
                overdue.get(0).listName().getValue().equals("خانه")
                        && overdue.get(1).listName().getValue().equals("دانشگاه")
                        && overdue.get(2).listName().getValue().equals("دانشگاه"));
    }

    private static void testOwnershipIsolation() {
        TestContext ctx = new TestContext();

        ctx.auth.register("ali", "secret123");
        ctx.auth.register("sara", "secret123");
        ctx.auth.login("ali", "secret123");
        TaskList aliList = ctx.listService.createList("شخصی علی");
        Task aliTask = ctx.taskService.addTask(aliList.getId(), "کار علی", Priority.HIGH, "2027-01-10");
        ctx.auth.logout();

        ctx.auth.login("sara", "secret123");
        checkThrowsMessage("Ownership: delete foreign list -> مورد یافت نشد", NotFoundException.DEFAULT_MESSAGE,
                () -> ctx.listService.deleteList(aliList.getId()));
        checkThrowsMessage("Ownership: view foreign list tasks -> مورد یافت نشد", NotFoundException.DEFAULT_MESSAGE,
                () -> ctx.taskService.getTasksOfList(aliList.getId()));
        checkThrowsMessage("Ownership: add task to foreign list -> مورد یافت نشد", NotFoundException.DEFAULT_MESSAGE,
                () -> ctx.taskService.addTask(aliList.getId(), "هک", Priority.LOW, null));
        checkThrowsMessage("Ownership: edit foreign task -> مورد یافت نشد", NotFoundException.DEFAULT_MESSAGE,
                () -> ctx.taskService.editTask(aliTask.getId(), "تغییر", null, DueDateAction.KEEP, null));
        checkThrowsMessage("Ownership: toggle foreign task -> مورد یافت نشد", NotFoundException.DEFAULT_MESSAGE,
                () -> ctx.taskService.changeTaskStatus(aliTask.getId(), TaskStatus.DONE));
        checkThrowsMessage("Ownership: delete foreign task -> مورد یافت نشد", NotFoundException.DEFAULT_MESSAGE,
                () -> ctx.taskService.deleteTask(aliTask.getId()));
        checkThrowsMessage("Ownership: missing ID -> مورد یافت نشد", NotFoundException.DEFAULT_MESSAGE,
                () -> ctx.taskService.getTasksOfList(9999L));
        check("Ownership: ali's data untouched",
                ctx.listRepo.findById(aliList.getId()).isPresent()
                        && ctx.taskRepo.findById(aliTask.getId()).isPresent()
                        && aliTask.getTitle().getValue().equals("کار علی"));
    }

    private static void check(String name, boolean condition) {
        if (condition) {
            passed++;
            System.out.println("[PASS] " + name);
        } else {
            failed++;
            System.out.println("[FAIL] " + name);
        }
    }

    private static void checkThrows(String name, Runnable action) {
        try {
            action.run();
            failed++;
            System.out.println("[FAIL] " + name + " (expected exception, got none)");
        } catch (RuntimeException e) {
            passed++;
            System.out.println("[PASS] " + name + " -> " + e.getMessage());
        }
    }

    private static void checkThrowsMessage(String name, String expectedMessage, Runnable action) {
        try {
            action.run();
            failed++;
            System.out.println("[FAIL] " + name + " (expected exception, got none)");
        } catch (RuntimeException e) {
            if (expectedMessage.equals(e.getMessage())) {
                passed++;
                System.out.println("[PASS] " + name);
            } else {
                failed++;
                System.out.println("[FAIL] " + name + " (expected '" + expectedMessage + "', got '" + e.getMessage() + "')");
            }
        }
    }
}

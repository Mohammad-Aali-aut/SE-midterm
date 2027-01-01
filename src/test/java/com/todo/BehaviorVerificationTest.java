package com.todo;

import com.todo.cli.TodoCli;
import com.todo.model.Priority;
import com.todo.model.Task;
import com.todo.model.TaskList;
import com.todo.model.TaskStatus;
import com.todo.model.User;
import com.todo.service.AuthService;
import com.todo.service.TaskListService;
import com.todo.service.TaskListService.TaskListSummary;
import com.todo.service.TaskService;
import com.todo.service.TaskService.DueDateAction;
import com.todo.service.TaskService.OverdueTaskItem;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class BehaviorVerificationTest {
    private static int passed = 0;
    private static int failed = 0;

    static class MutableClock extends Clock {
        private LocalDate currentDate;
        private final ZoneId zone = ZoneId.of("UTC");

        MutableClock(LocalDate initial) {
            this.currentDate = initial;
        }

        void setDate(LocalDate date) {
            this.currentDate = date;
        }

        @Override
        public ZoneId getZone() {
            return zone;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return currentDate.atStartOfDay(zone).toInstant();
        }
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
        Map<Long, User> users = new LinkedHashMap<>();
        AuthService auth = new AuthService(users);

        User u1 = auth.register("  ali  ", "pass1234");
        check("US1: trims username", "ali".equals(u1.getUsername()));
        check("US1: password stored as hash, not plaintext", !u1.getPasswordHash().contains("pass1234"));

        checkThrows("US1: duplicate trimmed username rejected", () -> auth.register("ali", "another99"));
        checkThrows("US1: empty username rejected", () -> auth.register("   ", "pass1234"));
        checkThrows("US1: short password (<8) rejected", () -> auth.register("reza", "1234567"));
        check("US1: failed signups do not add users", users.size() == 1);
    }

    private static void testUS2_Login() {
        Map<Long, User> users = new LinkedHashMap<>();
        AuthService auth = new AuthService(users);
        auth.register("ali", "secret123");

        checkThrows("US2: wrong password rejected", () -> auth.login("ali", "wrongpass"));
        check("US2: remains guest on failed login", !auth.isLoggedIn());

        checkThrows("US2: unknown user rejected", () -> auth.login("ghost", "secret123"));
        check("US2: still guest", !auth.isLoggedIn());

        User logged = auth.login("  ali ", "secret123");
        check("US2: valid login succeeds", auth.isLoggedIn() && logged.getUsername().equals("ali"));
    }

    private static void testUS3_LogoutAndAuthGuard() {
        Map<Long, User> users = new LinkedHashMap<>();
        Map<Long, TaskList> lists = new LinkedHashMap<>();
        Map<Long, Task> tasks = new LinkedHashMap<>();
        AuthService auth = new AuthService(users);
        TaskListService listService = new TaskListService(lists, tasks, auth);
        TaskService taskService = new TaskService(lists, tasks, auth);

        auth.register("ali", "secret123");
        auth.login("ali", "secret123");
        auth.logout();

        check("US3: logged out", !auth.isLoggedIn());
        checkThrows("US3: US4 blocked after logout", () -> listService.createList("Work"));
        checkThrows("US3: US5 blocked after logout", listService::getUserLists);
        checkThrows("US3: US12 blocked after logout", taskService::getOverdueTasks);
    }

    private static void testUS4_CreateList() {
        Map<Long, User> users = new LinkedHashMap<>();
        Map<Long, TaskList> lists = new LinkedHashMap<>();
        Map<Long, Task> tasks = new LinkedHashMap<>();
        AuthService auth = new AuthService(users);
        TaskListService listService = new TaskListService(lists, tasks, auth);

        auth.register("ali", "secret123");
        auth.register("sara", "secret123");
        auth.login("ali", "secret123");

        TaskList l1 = listService.createList("  دانشگاه  ");
        check("US4: trimmed list name saved", "دانشگاه".equals(l1.getName()));
        checkThrows("US4: duplicate list name for same user rejected", () -> listService.createList("دانشگاه"));
        checkThrows("US4: empty list name rejected", () -> listService.createList("   "));
        checkThrows("US4: >40 chars list name rejected", () -> listService.createList("a".repeat(41)));

        auth.logout();
        auth.login("sara", "secret123");
        TaskList saraList = listService.createList("دانشگاه");
        check("US4: another user can reuse same list name", saraList.getName().equals("دانشگاه"));
    }

    private static void testUS5_ViewLists() {
        Map<Long, User> users = new LinkedHashMap<>();
        Map<Long, TaskList> lists = new LinkedHashMap<>();
        Map<Long, Task> tasks = new LinkedHashMap<>();
        MutableClock clock = new MutableClock(LocalDate.of(2027, 1, 1));
        AuthService auth = new AuthService(users);
        TaskListService listService = new TaskListService(lists, tasks, auth);
        TaskService taskService = new TaskService(lists, tasks, auth, clock);

        auth.register("ali", "secret123");
        auth.login("ali", "secret123");
        check("US5: no lists initially", listService.getUserLists().isEmpty());

        TaskList emptyList = listService.createList("خالی");
        TaskList workList = listService.createList("کار");
        Task t1 = taskService.addTask(workList.getId(), "گزارش", Priority.HIGH, "2027-01-10");
        taskService.addTask(workList.getId(), "ایمیل", Priority.LOW, "");
        taskService.changeTaskStatus(t1.getId(), TaskStatus.DONE);

        List<TaskListSummary> summaries = listService.getUserLists();
        check("US5: returns 2 lists", summaries.size() == 2);
        check("US5: empty list shows 0 remaining",
                summaries.get(0).id() == emptyList.getId() && summaries.get(0).incompleteCount() == 0);
        check("US5: work list counts only incomplete tasks (1)",
                summaries.get(1).id() == workList.getId() && summaries.get(1).incompleteCount() == 1);
    }

    private static void testUS6_DeleteList() {
        Map<Long, User> users = new LinkedHashMap<>();
        Map<Long, TaskList> lists = new LinkedHashMap<>();
        Map<Long, Task> tasks = new LinkedHashMap<>();
        MutableClock clock = new MutableClock(LocalDate.of(2027, 1, 1));
        AuthService auth = new AuthService(users);
        TaskListService listService = new TaskListService(lists, tasks, auth);
        TaskService taskService = new TaskService(lists, tasks, auth, clock);

        auth.register("ali", "secret123");
        auth.login("ali", "secret123");

        TaskList l1 = listService.createList("موقت");
        TaskList l2 = listService.createList("دارای کار انجام‌شده");
        Task doneTask = taskService.addTask(l2.getId(), "تمرین", Priority.MEDIUM, null);
        taskService.changeTaskStatus(doneTask.getId(), TaskStatus.DONE);

        listService.deleteList(l1.getId());
        check("US6: empty list deleted", !lists.containsKey(l1.getId()));

        checkThrows("US6: list with only completed task cannot be deleted", () -> listService.deleteList(l2.getId()));
        check("US6: rejected delete leaves list intact", lists.containsKey(l2.getId()));
    }

    private static void testUS7_AddTask() {
        Map<Long, User> users = new LinkedHashMap<>();
        Map<Long, TaskList> lists = new LinkedHashMap<>();
        Map<Long, Task> tasks = new LinkedHashMap<>();
        MutableClock clock = new MutableClock(LocalDate.of(2027, 1, 1));
        AuthService auth = new AuthService(users);
        TaskListService listService = new TaskListService(lists, tasks, auth);
        TaskService taskService = new TaskService(lists, tasks, auth, clock);

        auth.register("ali", "secret123");
        auth.login("ali", "secret123");
        TaskList l = listService.createList("درس");

        Task t1 = taskService.addTask(l.getId(), "  مطالعه  ", Priority.HIGH, "2027-01-01");
        Task t2 = taskService.addTask(l.getId(), "مطالعه", Priority.LOW, "");
        check("US7: trimmed title & today due date allowed",
                t1.getTitle().equals("مطالعه") && LocalDate.of(2027, 1, 1).equals(t1.getDueDate()));
        check("US7: duplicate title allowed with unique id",
                t2.getTitle().equals("مطالعه") && t2.getId() != t1.getId());
        check("US7: optional due date null & initial status PENDING",
                t2.getDueDate() == null && t2.getStatus() == TaskStatus.PENDING);

        checkThrows("US7: empty title rejected", () -> taskService.addTask(l.getId(), "   ", Priority.LOW, null));
        checkThrows("US7: >80 char title rejected", () -> taskService.addTask(l.getId(), "x".repeat(81), Priority.LOW, null));
        checkThrows("US7: past due date rejected", () -> taskService.addTask(l.getId(), "تست", Priority.LOW, "2026-12-31"));
        checkThrows("US7: invalid calendar date 2027-02-30 rejected", () -> taskService.addTask(l.getId(), "تست", Priority.LOW, "2027-02-30"));
        check("US7: invalid adds do not pollute tasks", tasks.size() == 2);
    }

    private static void testUS8_ViewTasks() {
        Map<Long, User> users = new LinkedHashMap<>();
        Map<Long, TaskList> lists = new LinkedHashMap<>();
        Map<Long, Task> tasks = new LinkedHashMap<>();
        MutableClock clock = new MutableClock(LocalDate.of(2027, 1, 1));
        AuthService auth = new AuthService(users);
        TaskListService listService = new TaskListService(lists, tasks, auth);
        TaskService taskService = new TaskService(lists, tasks, auth, clock);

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
        TodoCli cli = new TodoCli(auth, listService, taskService,
                new ByteArrayInputStream(script.getBytes(StandardCharsets.UTF_8)),
                new PrintStream(baos, true, StandardCharsets.UTF_8));
        cli.start();
        String output = baos.toString(StandardCharsets.UTF_8);

        check("US8: empty list displays message", output.contains("این فهرست خالی است."));
        check("US8: task without due date displays «بدون مهلت»", output.contains("بدون مهلت"));
        check("US8: task shows title, priority, status",
                output.contains("خرید نان") && output.contains("متوسط") && output.contains("انجام‌نشده"));
    }

    private static void testUS9_EditTask() {
        Map<Long, User> users = new LinkedHashMap<>();
        Map<Long, TaskList> lists = new LinkedHashMap<>();
        Map<Long, Task> tasks = new LinkedHashMap<>();
        MutableClock clock = new MutableClock(LocalDate.of(2027, 1, 1));
        AuthService auth = new AuthService(users);
        TaskListService listService = new TaskListService(lists, tasks, auth);
        TaskService taskService = new TaskService(lists, tasks, auth, clock);

        auth.register("ali", "secret123");
        auth.login("ali", "secret123");
        TaskList l = listService.createList("پروژه");
        Task t = taskService.addTask(l.getId(), "عنوان قدیم", Priority.LOW, "2027-01-10");

        // atomic failure: valid new title + valid priority + INVALID past due date -> nothing changes!
        checkThrows("US9: invalid due date rejects entire edit atomically",
                () -> taskService.editTask(t.getId(), "عنوان جدید", Priority.HIGH, DueDateAction.SET, "2026-01-01"));
        check("US9: title unchanged after failed edit", t.getTitle().equals("عنوان قدیم"));
        check("US9: priority unchanged after failed edit", t.getPriority() == Priority.LOW);
        check("US9: dueDate unchanged after failed edit", LocalDate.of(2027, 1, 10).equals(t.getDueDate()));

        // valid edit + remove due date
        taskService.editTask(t.getId(), "عنوان جدید", Priority.HIGH, DueDateAction.CLEAR, null);
        check("US9: valid edit updates title, priority and removes dueDate",
                t.getTitle().equals("عنوان جدید") && t.getPriority() == Priority.HIGH && t.getDueDate() == null);

        // completed task cannot be edited
        taskService.changeTaskStatus(t.getId(), TaskStatus.DONE);
        checkThrows("US9: completed task cannot be edited",
                () -> taskService.editTask(t.getId(), "تغییر", null, DueDateAction.KEEP, null));
        check("US9: completed task remains unchanged", t.getTitle().equals("عنوان جدید"));
    }

    private static void testUS10_ChangeStatus() {
        Map<Long, User> users = new LinkedHashMap<>();
        Map<Long, TaskList> lists = new LinkedHashMap<>();
        Map<Long, Task> tasks = new LinkedHashMap<>();
        MutableClock clock = new MutableClock(LocalDate.of(2027, 1, 1));
        AuthService auth = new AuthService(users);
        TaskListService listService = new TaskListService(lists, tasks, auth);
        TaskService taskService = new TaskService(lists, tasks, auth, clock);

        auth.register("ali", "secret123");
        auth.login("ali", "secret123");
        TaskList l = listService.createList("کارها");
        Task t = taskService.addTask(l.getId(), "تست", Priority.MEDIUM, null);

        checkThrows("US10: setting already PENDING rejected", () -> taskService.changeTaskStatus(t.getId(), TaskStatus.PENDING));

        taskService.changeTaskStatus(t.getId(), TaskStatus.DONE);
        check("US10: marked DONE updates US5 count to 0", listService.getUserLists().get(0).incompleteCount() == 0);
        checkThrows("US10: setting already DONE rejected", () -> taskService.changeTaskStatus(t.getId(), TaskStatus.DONE));

        taskService.changeTaskStatus(t.getId(), TaskStatus.PENDING);
        check("US10: reverted to PENDING updates US5 count to 1", listService.getUserLists().get(0).incompleteCount() == 1);
    }

    private static void testUS11_DeleteTaskAndCliConfirmation() {
        Map<Long, User> users = new LinkedHashMap<>();
        Map<Long, TaskList> lists = new LinkedHashMap<>();
        Map<Long, Task> tasks = new LinkedHashMap<>();
        MutableClock clock = new MutableClock(LocalDate.of(2027, 1, 1));
        AuthService auth = new AuthService(users);
        TaskListService listService = new TaskListService(lists, tasks, auth);
        TaskService taskService = new TaskService(lists, tasks, auth, clock);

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
                "0"
        ) + "\n";

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        TodoCli cli = new TodoCli(auth, listService, taskService,
                new ByteArrayInputStream(script.getBytes(StandardCharsets.UTF_8)),
                new PrintStream(baos, true, StandardCharsets.UTF_8));
        cli.start();
        String output = baos.toString(StandardCharsets.UTF_8);

        check("US11: cancel confirmation preserves task", output.contains("حذف کار لغو شد."));
        check("US11: confirmed deletion deletes both pending and done tasks", tasks.isEmpty());
    }

    private static void testUS12_OverdueTasks() {
        Map<Long, User> users = new LinkedHashMap<>();
        Map<Long, TaskList> lists = new LinkedHashMap<>();
        Map<Long, Task> tasks = new LinkedHashMap<>();
        MutableClock clock = new MutableClock(LocalDate.of(2027, 1, 1));
        AuthService auth = new AuthService(users);
        TaskListService listService = new TaskListService(lists, tasks, auth);
        TaskService taskService = new TaskService(lists, tasks, auth, clock);

        auth.register("ali", "secret123");
        auth.login("ali", "secret123");
        TaskList l1 = listService.createList("دانشگاه");
        TaskList l2 = listService.createList("خانه");

        Task t1 = taskService.addTask(l1.getId(), "کار مهلت ۳ ژانویه", Priority.HIGH, "2027-01-03");
        Task t2 = taskService.addTask(l2.getId(), "کار مهلت ۱ ژانویه (id=2)", Priority.LOW, "2027-01-01");
        Task t3 = taskService.addTask(l1.getId(), "کار مهلت ۱ ژانویه (id=3)", Priority.MEDIUM, "2027-01-01");
        Task t4 = taskService.addTask(l1.getId(), "کار انجام‌شده مهلت ۱ ژانویه", Priority.HIGH, "2027-01-01");
        taskService.changeTaskStatus(t4.getId(), TaskStatus.DONE);
        taskService.addTask(l2.getId(), "کار مهلت امروز ۵ ژانویه", Priority.LOW, "2027-01-05");
        taskService.addTask(l2.getId(), "کار بدون مهلت", Priority.LOW, "");

        // advance date to 2027-01-05
        clock.setDate(LocalDate.of(2027, 1, 5));

        List<OverdueTaskItem> overdue = taskService.getOverdueTasks();
        check("US12: returns exactly 3 pending overdue tasks", overdue.size() == 3);
        check("US12: sorted oldest due date first, then ascending id",
                overdue.get(0).task().getId() == t2.getId()
                        && overdue.get(1).task().getId() == t3.getId()
                        && overdue.get(2).task().getId() == t1.getId());
        check("US12: includes parent list names",
                overdue.get(0).listName().equals("خانه")
                        && overdue.get(1).listName().equals("دانشگاه")
                        && overdue.get(2).listName().equals("دانشگاه"));
    }

    private static void testOwnershipIsolation() {
        Map<Long, User> users = new LinkedHashMap<>();
        Map<Long, TaskList> lists = new LinkedHashMap<>();
        Map<Long, Task> tasks = new LinkedHashMap<>();
        MutableClock clock = new MutableClock(LocalDate.of(2027, 1, 1));
        AuthService auth = new AuthService(users);
        TaskListService listService = new TaskListService(lists, tasks, auth);
        TaskService taskService = new TaskService(lists, tasks, auth, clock);

        auth.register("ali", "secret123");
        auth.register("sara", "secret123");
        auth.login("ali", "secret123");
        TaskList aliList = listService.createList("شخصی علی");
        Task aliTask = taskService.addTask(aliList.getId(), "کار علی", Priority.HIGH, "2027-01-10");
        auth.logout();

        auth.login("sara", "secret123");
        checkThrowsMessage("Ownership: delete foreign list -> مورد یافت نشد", "مورد یافت نشد",
                () -> listService.deleteList(aliList.getId()));
        checkThrowsMessage("Ownership: view foreign list tasks -> مورد یافت نشد", "مورد یافت نشد",
                () -> taskService.getTasksOfList(aliList.getId()));
        checkThrowsMessage("Ownership: add task to foreign list -> مورد یافت نشد", "مورد یافت نشد",
                () -> taskService.addTask(aliList.getId(), "هک", Priority.LOW, null));
        checkThrowsMessage("Ownership: edit foreign task -> مورد یافت نشد", "مورد یافت نشد",
                () -> taskService.editTask(aliTask.getId(), "تغییر", null, DueDateAction.KEEP, null));
        checkThrowsMessage("Ownership: toggle foreign task -> مورد یافت نشد", "مورد یافت نشد",
                () -> taskService.changeTaskStatus(aliTask.getId(), TaskStatus.DONE));
        checkThrowsMessage("Ownership: delete foreign task -> مورد یافت نشد", "مورد یافت نشد",
                () -> taskService.deleteTask(aliTask.getId()));
        checkThrowsMessage("Ownership: missing ID -> مورد یافت نشد", "مورد یافت نشد",
                () -> taskService.getTasksOfList(9999L));
        check("Ownership: ali's data untouched",
                lists.containsKey(aliList.getId()) && tasks.containsKey(aliTask.getId()) && aliTask.getTitle().equals("کار علی"));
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

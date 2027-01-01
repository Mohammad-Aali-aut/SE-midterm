package com.todo;

import com.todo.exception.DataAccessException;
import com.todo.model.DueDate;
import com.todo.model.ListName;
import com.todo.model.PasswordHash;
import com.todo.model.Priority;
import com.todo.model.Task;
import com.todo.model.TaskList;
import com.todo.model.TaskStatus;
import com.todo.model.TaskTitle;
import com.todo.model.User;
import com.todo.model.Username;
import com.todo.repository.TaskListRepository;
import com.todo.repository.TaskRepository;
import com.todo.repository.UserRepository;
import com.todo.repository.memory.InMemoryTaskListRepository;
import com.todo.repository.memory.InMemoryTaskRepository;
import com.todo.repository.memory.InMemoryUserRepository;

import java.time.LocalDate;
import java.util.Set;

/**
 * Contract tests verifying repository postconditions, empty-vs-error distinction,
 * and LSP substitutability for repository implementations.
 */
public class RepositoryContractTest {
    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        verifyUserRepositoryContract(new InMemoryUserRepository());
        verifyTaskListRepositoryContract(new InMemoryTaskListRepository());
        verifyTaskRepositoryContract(new InMemoryTaskRepository());

        System.out.println("========================================");
        System.out.println("CONTRACT TESTS PASSED: " + passed + " | FAILED: " + failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void verifyUserRepositoryContract(UserRepository repo) {
        check("UserRepo: missing id returns Optional.empty (not exception)", repo.findById(404L).isEmpty());
        check("UserRepo: missing username returns Optional.empty", repo.findByUsername(new Username("nobody")).isEmpty());

        long id = repo.nextId();
        User u = new User(id, new Username("ali"), new PasswordHash("salt:hash"));
        repo.save(u);

        check("UserRepo: findById returns saved user", repo.findById(id).map(User::getUsername).map(Username::getValue).orElse("").equals("ali"));
        check("UserRepo: findByUsername returns saved user", repo.findByUsername(new Username("ali")).isPresent());
        check("UserRepo: existsByUsername true for saved user", repo.existsByUsername(new Username("ali")));
        checkThrowsDataAccess("UserRepo: save(null) throws DataAccessException", () -> repo.save(null));
        checkThrowsDataAccess("UserRepo: findByUsername(null) throws DataAccessException", () -> repo.findByUsername(null));
    }

    private static void verifyTaskListRepositoryContract(TaskListRepository repo) {
        check("ListRepo: missing id returns Optional.empty", repo.findById(404L).isEmpty());
        check("ListRepo: owner with no lists returns empty list", repo.findByOwnerId(99L).isEmpty());

        TaskList l1 = new TaskList(repo.nextId(), 1L, new ListName("کار"));
        TaskList l2 = new TaskList(repo.nextId(), 1L, new ListName("خانه"));
        TaskList other = new TaskList(repo.nextId(), 2L, new ListName("کار"));
        repo.save(l1);
        repo.save(l2);
        repo.save(other);

        check("ListRepo: findByOwnerId returns only owner lists", repo.findByOwnerId(1L).size() == 2);
        check("ListRepo: existsByOwnerIdAndName distinguishes owners",
                repo.existsByOwnerIdAndName(1L, new ListName("کار"))
                        && !repo.existsByOwnerIdAndName(2L, new ListName("خانه")));
        check("ListRepo: deleteById removes target without affecting others",
                repo.deleteById(l1.getId()) && repo.findById(l1.getId()).isEmpty() && repo.findById(l2.getId()).isPresent());
        check("ListRepo: deleteById on absent id returns false", !repo.deleteById(999L));
        checkThrowsDataAccess("ListRepo: save(null) throws DataAccessException", () -> repo.save(null));
    }

    private static void verifyTaskRepositoryContract(TaskRepository repo) {
        check("TaskRepo: missing id returns Optional.empty", repo.findById(404L).isEmpty());
        check("TaskRepo: absent listId returns empty list", repo.findByListId(404L).isEmpty());

        Task t1 = new Task(repo.nextId(), 10L, new TaskTitle("تست ۱"), Priority.HIGH, new DueDate(LocalDate.of(2027, 1, 2)));
        Task t2 = new Task(repo.nextId(), 10L, new TaskTitle("تست ۲"), Priority.LOW, null);
        Task t3 = new Task(repo.nextId(), 20L, new TaskTitle("تست ۳"), Priority.MEDIUM, null);
        t2.changeStatus(TaskStatus.DONE);
        repo.save(t1);
        repo.save(t2);
        repo.save(t3);

        check("TaskRepo: countByListId counts all tasks", repo.countByListId(10L) == 2);
        check("TaskRepo: countByListIdAndStatus counts only PENDING", repo.countByListIdAndStatus(10L, TaskStatus.PENDING) == 1);
        check("TaskRepo: findByListIds gathers tasks across lists", repo.findByListIds(Set.of(10L, 20L)).size() == 3);

        // updating t1 leaves t2 and t3 untouched
        t1.edit(new TaskTitle("تست ۱ ویرایش‌شده"), Priority.LOW, null, LocalDate.of(2027, 1, 1));
        repo.save(t1);
        check("TaskRepo: updating one task preserves others",
                repo.findById(t1.getId()).orElseThrow().getTitle().getValue().equals("تست ۱ ویرایش‌شده")
                        && repo.findById(t2.getId()).orElseThrow().getTitle().getValue().equals("تست ۲"));

        check("TaskRepo: deleteById removes target only",
                repo.deleteById(t1.getId()) && repo.findById(t1.getId()).isEmpty() && repo.countByListId(10L) == 1);
        checkThrowsDataAccess("TaskRepo: save(null) throws DataAccessException", () -> repo.save(null));
        checkThrowsDataAccess("TaskRepo: findByListIds(null) throws DataAccessException", () -> repo.findByListIds(null));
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

    private static void checkThrowsDataAccess(String name, Runnable action) {
        try {
            action.run();
            failed++;
            System.out.println("[FAIL] " + name + " (expected DataAccessException)");
        } catch (DataAccessException e) {
            passed++;
            System.out.println("[PASS] " + name);
        }
    }
}

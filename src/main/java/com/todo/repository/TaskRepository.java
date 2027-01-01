package com.todo.repository;

import com.todo.exception.DataAccessException;
import com.todo.model.Task;
import com.todo.model.TaskStatus;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Contract for storing and querying {@link Task} entities.
 * Absent records return {@link Optional#empty()} or an empty {@link List},
 * while storage-layer failures throw {@link DataAccessException}.
 */
public interface TaskRepository {

    /**
     * Generates a new unique positive identifier for a task.
     *
     * @return next positive task id
     * @throws DataAccessException if id generation fails
     */
    long nextId();

    /**
     * Persists a new or updated task without altering unrelated tasks.
     * Precondition: {@code task != null}.
     * Postcondition: {@code findById(task.getId())} returns the saved task.
     *
     * @param task task entity to store
     * @return stored task
     * @throws DataAccessException if storage write fails
     */
    Task save(Task task);

    /**
     * Finds a task by identifier.
     *
     * @param id task id
     * @return {@link Optional#of(Object)} if found, or {@link Optional#empty()} if absent
     * @throws DataAccessException if data access fails
     */
    Optional<Task> findById(long id);

    /**
     * Returns all tasks belonging to a specific list.
     *
     * @param listId list id
     * @return non-null list of tasks (empty if list has no tasks)
     * @throws DataAccessException if data access fails
     */
    List<Task> findByListId(long listId);

    /**
     * Returns all tasks whose {@code listId} is contained in {@code listIds}.
     * Precondition: {@code listIds != null}.
     *
     * @param listIds set of list ids
     * @return non-null list of matching tasks (empty if none match)
     * @throws DataAccessException if data access fails
     */
    List<Task> findByListIds(Set<Long> listIds);

    /**
     * Counts all tasks (regardless of status) in a list.
     *
     * @param listId list id
     * @return total task count (>= 0)
     * @throws DataAccessException if data access fails
     */
    int countByListId(long listId);

    /**
     * Counts tasks in a list that match a specific status.
     * Precondition: {@code status != null}.
     *
     * @param listId list id
     * @param status target status
     * @return matching task count (>= 0)
     * @throws DataAccessException if data access fails
     */
    int countByListIdAndStatus(long listId, TaskStatus status);

    /**
     * Deletes a task by identifier.
     * Postcondition: if removed, {@code findById(id)} returns {@link Optional#empty()}.
     *
     * @param id task id
     * @return {@code true} if task existed and was deleted, {@code false} if absent
     * @throws DataAccessException if deletion fails at the storage layer
     */
    boolean deleteById(long id);
}

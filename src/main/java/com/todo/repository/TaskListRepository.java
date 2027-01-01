package com.todo.repository;

import com.todo.exception.DataAccessException;
import com.todo.model.ListName;
import com.todo.model.TaskList;

import java.util.List;
import java.util.Optional;

/**
 * Contract for storing and querying {@link TaskList} entities.
 * Search methods return {@link Optional#empty()} or an empty {@link List} when no
 * matching record exists, and throw {@link DataAccessException} only on storage errors.
 */
public interface TaskListRepository {

    /**
     * Generates a new unique positive identifier for a task list.
     *
     * @return next positive list id
     * @throws DataAccessException if id generation fails
     */
    long nextId();

    /**
     * Persists a new or updated task list.
     * Precondition: {@code list != null}.
     * Postcondition: {@code findById(list.getId())} returns the saved list.
     *
     * @param list task list entity to store
     * @return stored task list
     * @throws DataAccessException if storage write fails
     */
    TaskList save(TaskList list);

    /**
     * Finds a task list by identifier.
     *
     * @param id list id
     * @return {@link Optional#of(Object)} if found, or {@link Optional#empty()} if absent
     * @throws DataAccessException if data access fails
     */
    Optional<TaskList> findById(long id);

    /**
     * Returns all lists owned by the specified user.
     *
     * @param ownerId owner user id
     * @return non-null list (empty if the user owns no lists)
     * @throws DataAccessException if data access fails
     */
    List<TaskList> findByOwnerId(long ownerId);

    /**
     * Checks whether the given owner already has a list with the given name.
     * Precondition: {@code name != null}.
     *
     * @param ownerId owner user id
     * @param name    list name
     * @return {@code true} if a duplicate exists for this owner
     * @throws DataAccessException if data access fails
     */
    boolean existsByOwnerIdAndName(long ownerId, ListName name);

    /**
     * Deletes a task list by id.
     * Postcondition: if removed, {@code findById(id)} returns {@link Optional#empty()}.
     *
     * @param id list id
     * @return {@code true} if a list existed and was removed, {@code false} if absent
     * @throws DataAccessException if deletion fails at the storage layer
     */
    boolean deleteById(long id);
}

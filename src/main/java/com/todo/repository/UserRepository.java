package com.todo.repository;

import com.todo.exception.DataAccessException;
import com.todo.model.User;
import com.todo.model.Username;

import java.util.Optional;

/**
 * Contract for storing and querying {@link User} entities.
 * Search methods distinguish an empty result ({@link Optional#empty()}) from a
 * storage failure ({@link DataAccessException}).
 */
public interface UserRepository {

    /**
     * Generates a new unique positive identifier for a user.
     *
     * @return next positive user id
     * @throws DataAccessException if id generation fails at the storage layer
     */
    long nextId();

    /**
     * Persists a new or updated user.
     * Precondition: {@code user != null}.
     * Postcondition: {@code findById(user.getId())} returns the saved user.
     *
     * @param user user entity to store
     * @return stored user
     * @throws DataAccessException if storage write fails
     */
    User save(User user);

    /**
     * Finds a user by identifier.
     *
     * @param id user id
     * @return {@link Optional#of(Object)} if found, or {@link Optional#empty()} if no user has this id
     * @throws DataAccessException if data access fails
     */
    Optional<User> findById(long id);

    /**
     * Finds a user by normalized {@link Username}.
     * Precondition: {@code username != null}.
     *
     * @param username target username
     * @return {@link Optional#of(Object)} if found, or {@link Optional#empty()} if no matching user exists
     * @throws DataAccessException if data access fails
     */
    Optional<User> findByUsername(Username username);

    /**
     * Checks whether a user with the given username already exists.
     * Precondition: {@code username != null}.
     *
     * @param username target username
     * @return {@code true} if a user with that username exists, {@code false} otherwise
     * @throws DataAccessException if data access fails
     */
    boolean existsByUsername(Username username);
}


package com.usermanagement.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;

import org.springframework.stereotype.Service;

import com.usermanagement.DTO.UserRequest;
import com.usermanagement.model.User;
import com.usermanagement.repository.UserRepository;

@Service
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    // Add user
    public User addUser(UserRequest request) {

        boolean emailExists =
                userRepository.existsByEmailIgnoreCase(request.getEmail());

        if (emailExists) {
            throw new IllegalArgumentException("Email already exists");
        }

        boolean usernameExists =
                userRepository.existsByUsernameIgnoreCase(request.getUsername());

        if (usernameExists) {
            throw new IllegalArgumentException("Username already exists");
        }

        User user = new User();

        // MongoDB automatically generates the ID
        user.setFullName(request.getFullName());
        user.setEmail(request.getEmail());
        user.setPhone(request.getPhone());
        user.setUsername(request.getUsername());
        user.setPassword(request.getPassword());
        user.setRole(request.getRole());
        user.setActive(true);

        return userRepository.save(user);
    }

    // Get all users
    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    // Get user by ID
    public User getUserById(String id) {

        return userRepository.findById(id)
                .orElseThrow(() ->
                        new NoSuchElementException("User not found"));
    }

    // Update user
    public User updateUser(String id, UserRequest request) {

        User user = getUserById(id);

        boolean emailExists =
                userRepository.existsByEmailIgnoreCaseAndIdNot(
                        request.getEmail(), id);

        if (emailExists) {
            throw new IllegalArgumentException("Email already exists");
        }

        boolean usernameExists =
                userRepository.existsByUsernameIgnoreCaseAndIdNot(
                        request.getUsername(), id);

        if (usernameExists) {
            throw new IllegalArgumentException("Username already exists");
        }

        user.setFullName(request.getFullName());
        user.setEmail(request.getEmail());
        user.setPhone(request.getPhone());
        user.setUsername(request.getUsername());
        user.setPassword(request.getPassword());
        user.setRole(request.getRole());

        return userRepository.save(user);
    }

    // Delete user
    public void deleteUser(String id) {

        User user = getUserById(id);

        userRepository.delete(user);
    }

    // Search user by username
    public User getUserByUsername(String username) {

        return userRepository.findByUsernameIgnoreCase(username)
                .orElseThrow(() ->
                        new NoSuchElementException("User not found"));
    }

    // Activate or deactivate user
    public User updateUserStatus(String id, boolean active) {

        User user = getUserById(id);

        user.setActive(active);

        return userRepository.save(user);
    }

    // Add multiple users
    public List<User> addMultipleUsers(List<UserRequest> requests) {

        List<User> createdUsers = new ArrayList<>();

        for (UserRequest request : requests) {
            createdUsers.add(addUser(request));
        }

        return createdUsers;
    }
}

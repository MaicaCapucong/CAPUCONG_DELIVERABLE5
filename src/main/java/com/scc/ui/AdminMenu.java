package com.scc.ui;

import com.scc.dao.UserDao;
import com.scc.dao.ActivityLogDao;
import com.scc.model.User;
import com.scc.model.ActivityLog;
import java.util.List;
import java.util.Scanner;

public class AdminMenu {

    private final UserDao userDao;
    private final ActivityLogDao activityLogDao;
    private final Scanner sc;
    private final User currentAdmin;

    public AdminMenu(UserDao userDao, Scanner sc, User currentAdmin) {
        this.userDao = userDao;
        this.activityLogDao = new ActivityLogDao();
        this.sc = sc;
        this.currentAdmin = currentAdmin;
    }

    private void printUserTable(List<User> users) {
        System.out.println("-------------------------------------------------------");
        System.out.printf("%-5s | %-15s | %-18s | %-10s%n",
                "ID", "USERNAME", "ROLE", "STATUS");
        System.out.println("-------------------------------------------------------");

        if (users.isEmpty()) {
            System.out.println("     No records found");
        } else {
            for (User u : users) {
                System.out.printf("%-5d | %-15s | %-18s | %-10s%n",
                        u.id(), u.username(), u.roles(), u.status());
            }
        }

        System.out.println("-------------------------------------------------------");
    }

    // D7: Safe integer input
    private int readIntInput(String prompt) {
        while (true) {
            System.out.print(prompt);

            try {
                return Integer.parseInt(sc.nextLine().trim());
            } catch (NumberFormatException e) {
                System.out.println("Invalid input. Please enter a number.");
            }
        }
    }

    // D7: Validate roles
    private String readValidRole() {
        while (true) {
            System.out.println("Valid Roles: SECRETARY, BARANGAY OFFICIAL, RESIDENT");
            System.out.print("New Role (0 = Cancel): ");

            String role = sc.nextLine().trim().toUpperCase();

            if (role.equals("0")) {
                return null;
            }

            if (role.equals("SECRETARY")
                    || role.equals("BARANGAY OFFICIAL")
                    || role.equals("RESIDENT")) {
                return role;
            }

            System.out.println("Invalid role. Please try again.");
        }
    }

    // D7: Validate statuses
    private String readValidStatus() {
        while (true) {
            System.out.println("Valid Statuses: APPROVED, PENDING");
            System.out.print("New Status (0 = Cancel): ");

            String status = sc.nextLine().trim().toUpperCase();

            if (status.equals("0")) {
                return null;
            }

            if (status.equals("APPROVED") || status.equals("PENDING")) {
                return status;
            }

            System.out.println("Invalid status. Please try again.");
        }
    }

    public void display() {
        boolean running = true;

        while (running) {
            System.out.println("\n========================================");
            System.out.println("         ADMINISTRATIVE PANEL           ");
            System.out.println("========================================");
            System.out.println("1. View All System Users");
            System.out.println("2. View Pending Registrations");
            System.out.println("3. Approve User Account");
            System.out.println("4. Add New User");
            System.out.println("5. Update User");
            System.out.println("6. Delete User");
            System.out.println("7. View System Audit Logs");
            System.out.println("8. Logout");

            int choice = readIntInput("Enter choice: ");

            switch (choice) {
                case 1 -> viewAllUsers();
                case 2 -> viewPending();
                case 3 -> approveOne();
                case 4 -> addNewUser();
                case 5 -> updateUser();
                case 6 -> deleteUser();
                case 7 -> viewAuditLogs();
                case 8 -> {
                    running = false;
                    System.out.println("Logged out");
                }
                default -> System.out.println("Invalid choice");
            }
        }
    }

    private void viewAllUsers() {
        System.out.println("\n--- All Registered Accounts ---");
        printUserTable(userDao.getAllUsers());
    }

    private void viewPending() {
        System.out.println("\n--- Pending Approvals ---");
        printUserTable(userDao.getPendingUsers());
    }

    private void approveOne() {
        List<User> pending = userDao.getPendingUsers();

        if (pending.isEmpty()) {
            System.out.println("No pending accounts");
            return;
        }

        printUserTable(pending);

        int id = readIntInput("Enter User ID to approve (0 = Cancel): ");

        if (id == 0) {
            System.out.println("Approval cancelled");
            return;
        }

        boolean exists = pending.stream().anyMatch(u -> u.id() == id);

        if (!exists) {
            System.out.println("ID not in pending list");
            return;
        }

        if (userDao.approveUser(id, currentAdmin.id())) {
            System.out.println("User approved successfully!");
        } else {
            System.out.println("Approval failed");
        }
    }

    private void addNewUser() {
        System.out.print("Username: ");
        String u = sc.nextLine().trim();

        System.out.print("Password: ");
        String p = sc.nextLine().trim();

        String role = readValidRole();
        if (role == null) {
            System.out.println("Adding user cancelled");
            return;
        }

        String status = readValidStatus();
        if (status == null) {
            System.out.println("Adding user cancelled");
            return;
        }

        System.out.println(userDao.addUserWithStatus(u, p, role, status)
                ? "User added - Status: " + status
                : "Failed to add user");
    }

    // D7: Update user role and status
    private void updateUser() {
        List<User> users = userDao.getAllUsers();

        if (users.isEmpty()) {
            System.out.println("No users available");
            return;
        }

        printUserTable(users);

        int targetUserId = readIntInput("Target User ID (0 = Cancel): ");

        if (targetUserId == 0) {
            System.out.println("Update cancelled");
            return;
        }

        User targetUser = users.stream()
                .filter(u -> u.id() == targetUserId)
                .findFirst()
                .orElse(null);

        if (targetUser == null) {
            System.out.println("User ID not found");
            return;
        }

        // D7: Prevent modifying currently active admin account
        if (targetUserId == currentAdmin.id()) {
            System.out.println(
                    "WARNING: Modifying the currently active admin account is restricted.");
            return;
        }

        String newRole = readValidRole();

        if (newRole == null) {
            System.out.println("Update cancelled");
            return;
        }

        String newStatus = readValidStatus();

        if (newStatus == null) {
            System.out.println("Update cancelled");
            return;
        }

        boolean success = userDao.updateUserRoleAndStatus(
                targetUserId, newRole, newStatus, currentAdmin.id());

        if (success) {
            System.out.println("User role and status updated successfully!");
        } else {
            System.out.println("Update failed");
        }
    }

    private void deleteUser() {
        viewAllUsers();

        int id = readIntInput("User ID to DELETE (0 = Cancel): ");

        if (id == 0) {
            System.out.println("Delete cancelled");
            return;
        }

        System.out.print("Confirm (y/n): ");

        if (sc.nextLine().trim().equalsIgnoreCase("y")) {
            System.out.println(userDao.deleteUser(id)
                    ? "Deleted successfully"
                    : "Delete failed");
        } else {
            System.out.println("Delete cancelled");
        }
    }

    // D8: View and manage System Audit Logs
    private void viewAuditLogs() {
        boolean running = true;

        while (running) {
            System.out.println("\n========================================");
            System.out.println("         SYSTEM AUDIT LOGS              ");
            System.out.println("========================================");
            System.out.println("1. View All System Logs");
            System.out.println("2. Filter Logs by User ID");
            System.out.println("3. Clear Historical Logs");
            System.out.println("4. Back to Admin Menu");

            int choice = readIntInput("Enter choice: ");

            switch (choice) {
                case 1 -> printAuditLogs(activityLogDao.getAllLogs());

                case 2 -> {
                    int userId = readIntInput("Enter User ID to filter: ");
                    printAuditLogs(activityLogDao.getLogsByUserId(userId));
                }

                case 3 -> clearHistoricalLogs();

                case 4 -> running = false;

                default -> System.out.println("Invalid choice");
            }
        }
    }

    private void printAuditLogs(List<ActivityLog> logs) {
        System.out.println("\n-----------------------------------------------------------------------------------------------");
        System.out.printf("%-5s | %-8s | %-18s | %-35s | %-20s%n",
                "ID", "USER ID", "ACTION TYPE", "DESCRIPTION", "TIMESTAMP");
        System.out.println("-----------------------------------------------------------------------------------------------");

        if (logs.isEmpty()) {
            System.out.println("No audit logs found.");
        } else {
            for (ActivityLog log : logs) {
                System.out.printf("%-5d | %-8d | %-18s | %-35s | %-20s%n",
                        log.getId(),
                        log.getUserId(),
                        log.getActionType(),
                        log.getDescription(),
                        log.getTimestamp());
            }
        }

        System.out.println("-----------------------------------------------------------------------------------------------");
    }

    // D8: Safely clear historical logs
    private void clearHistoricalLogs() {
        System.out.println("\nWARNING: This will permanently clear historical audit logs.");
        System.out.print("Are you sure? (y/n): ");

        String confirmation = sc.nextLine().trim();

        if (confirmation.equalsIgnoreCase("y")) {
            if (activityLogDao.clearAllLogs()) {
                System.out.println("Historical audit logs cleared successfully.");
            } else {
                System.out.println("Failed to clear audit logs.");
            }
        } else {
            System.out.println("Clear operation cancelled.");
        }
    }
}
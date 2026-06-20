package com.jobtracker.console;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

/**
 * Phase 1 - a pure-Java terminal CRUD application.
 *
 * Stores {@link ConsoleJobApplication} objects in an in-memory {@link ArrayList} and lets you
 * Add, View, Update and Delete them from a menu. No Spring, no database - when the program
 * exits, the data is gone. That limitation is the point: Phase 3 fixes it with a real database,
 * and building CRUD by hand here is what makes the Spring version understandable later.
 *
 * Run this class directly (it has its own main method); it is completely separate from the
 * Spring Boot application.
 */
public class ConsoleApp {

    private final List<ConsoleJobApplication> applications = new ArrayList<>();
    private final Scanner scanner = new Scanner(System.in);
    private int nextId = 1;

    public static void main(String[] args) {
        new ConsoleApp().run();
    }

    private void run() {
        System.out.println("=== Job Application Tracker (Phase 1: pure Java) ===");
        try {
            boolean running = true;
            while (running) {
                printMenu();
                String choice = nextLine();
                switch (choice) {
                    case "1" -> addApplication();
                    case "2" -> viewApplications();
                    case "3" -> updateApplication();
                    case "4" -> deleteApplication();
                    case "5" -> running = false;
                    default -> System.out.println("Please choose a number from 1 to 5.");
                }
            }
        } catch (EndOfInput e) {
            // Input stream ended (Ctrl-D, or a piped input ran out) - exit cleanly.
            System.out.println();
        }
        System.out.println("Goodbye - good luck with the job hunt!");
    }

    private void printMenu() {
        System.out.println("""

                What would you like to do?
                  1) Add an application
                  2) View all applications
                  3) Update an application
                  4) Delete an application
                  5) Exit""");
        System.out.print("> ");
    }

    private void addApplication() {
        String company = prompt("Company");
        String position = prompt("Position");
        String status = prompt("Status (e.g. Applied, Interviewing, Offer, Rejected)");
        LocalDate deadline = promptDate("Deadline (yyyy-mm-dd, or blank for none)");
        String notes = prompt("Notes (optional)");

        ConsoleJobApplication app =
                new ConsoleJobApplication(nextId++, company, position, status, deadline, notes);
        applications.add(app);
        System.out.println("Added application #" + app.getId() + ".");
    }

    private void viewApplications() {
        if (applications.isEmpty()) {
            System.out.println("No applications yet. Add one with option 1.");
            return;
        }
        System.out.println("\nYou have " + applications.size() + " application(s):");
        for (ConsoleJobApplication app : applications) {
            System.out.println("  " + app);
        }
    }

    private void updateApplication() {
        ConsoleJobApplication app = findByIdInteractive();
        if (app == null) {
            return;
        }
        System.out.println("Leave a field blank to keep its current value.");

        String company = prompt("Company [" + app.getCompany() + "]");
        if (!company.isBlank()) {
            app.setCompany(company);
        }
        String position = prompt("Position [" + app.getPosition() + "]");
        if (!position.isBlank()) {
            app.setPosition(position);
        }
        String status = prompt("Status [" + app.getStatus() + "]");
        if (!status.isBlank()) {
            app.setStatus(status);
        }
        String deadlineInput =
                prompt("Deadline yyyy-mm-dd [" + (app.getDeadline() == null ? "none" : app.getDeadline()) + "]");
        if (!deadlineInput.isBlank()) {
            LocalDate parsed = parseDate(deadlineInput);
            if (parsed != null) {
                app.setDeadline(parsed);
            }
        }
        String notes = prompt("Notes [" + (app.getNotes() == null ? "" : app.getNotes()) + "]");
        if (!notes.isBlank()) {
            app.setNotes(notes);
        }
        System.out.println("Updated application #" + app.getId() + ".");
    }

    private void deleteApplication() {
        ConsoleJobApplication app = findByIdInteractive();
        if (app == null) {
            return;
        }
        applications.remove(app);
        System.out.println("Deleted application #" + app.getId() + ".");
    }

    // --- small helpers ---

    private ConsoleJobApplication findByIdInteractive() {
        if (applications.isEmpty()) {
            System.out.println("No applications yet. Add one with option 1.");
            return null;
        }
        viewApplications();
        String input = prompt("Enter the id of the application");
        try {
            int id = Integer.parseInt(input);
            ConsoleJobApplication match = findById(id);
            if (match == null) {
                System.out.println("No application with id " + id + ".");
            }
            return match;
        } catch (NumberFormatException e) {
            System.out.println("'" + input + "' is not a valid id.");
            return null;
        }
    }

    private ConsoleJobApplication findById(int id) {
        for (ConsoleJobApplication app : applications) {
            if (app.getId() == id) {
                return app;
            }
        }
        return null;
    }

    private String prompt(String label) {
        System.out.print(label + ": ");
        return nextLine();
    }

    /** Reads one trimmed line, or aborts to the main loop if the input stream has ended (EOF). */
    private String nextLine() {
        if (!scanner.hasNextLine()) {
            throw new EndOfInput();
        }
        return scanner.nextLine().trim();
    }

    /** Signals end of input so {@link #run()} can stop without a NoSuchElementException. */
    private static final class EndOfInput extends RuntimeException {
    }

    private LocalDate promptDate(String label) {
        String input = prompt(label);
        return input.isBlank() ? null : parseDate(input);
    }

    private LocalDate parseDate(String input) {
        try {
            return LocalDate.parse(input.trim());
        } catch (DateTimeParseException e) {
            System.out.println("Couldn't read '" + input + "' as a date - leaving it empty.");
            return null;
        }
    }
}

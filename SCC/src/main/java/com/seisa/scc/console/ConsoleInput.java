package com.seisa.scc.console;

import java.io.InputStream;
import java.io.PrintStream;
import java.time.DateTimeException;
import java.util.Locale;
import java.util.Scanner;
import java.util.function.Function;

/** Asks questions in the terminal and reads the answers. */
public final class ConsoleInput {
    private final Scanner in;
    private final PrintStream out;

    /**
     * @param in where answers are read from
     * @param out where questions are printed
     */
    public ConsoleInput(InputStream in, PrintStream out) {
        this.in = new Scanner(in);
        this.out = out;
    }

    /**
     * Asks one question.
     *
     * @return the answer without spaces around it; may be empty
     * @throws InputEndedException when there is no more input
     */
    String ask(String prompt) {
        out.print(prompt);
        out.flush();
        if (!in.hasNextLine()) {
            throw new InputEndedException();
        }
        return in.nextLine().strip();
    }

    /**
     * Asks for a password and returns it exactly as typed. The text stays visible, so
     * this is only used when there is no real terminal that can hide it.
     *
     * @throws InputEndedException when there is no more input
     */
    public char[] askVisiblePassword(String prompt) {
        out.print(prompt);
        out.flush();
        if (!in.hasNextLine()) {
            throw new InputEndedException();
        }
        return in.nextLine().toCharArray();
    }

    /**
     * Asks until the answer can be converted, so one typing mistake does not mean
     * starting the whole form again.
     *
     * @param prompt question to print
     * @param converter turns the text into a value, and throws when it cannot
     * @param hint explains what a valid answer looks like
     * @return the converted answer
     * @throws EntryCancelledException when the answer is blank
     * @throws InputEndedException when there is no more input
     */
    <T> T ask(String prompt, Function<String, T> converter, String hint) {
        while (true) {
            String answer = ask(prompt);
            if (answer.isEmpty()) {
                throw new EntryCancelledException();
            }
            try {
                return converter.apply(answer);
            } catch (IllegalArgumentException | DateTimeException e) {
                out.println(hint);
            }
        }
    }

    /**
     * Asks a question that is answered with y, yes, n, or no, in any case.
     *
     * @return {@code true} for yes
     * @throws EntryCancelledException when the answer is blank
     * @throws InputEndedException when there is no more input
     */
    boolean askYesOrNo(String prompt) {
        return ask(prompt, ConsoleInput::yesOrNo, "Enter y or n.");
    }

    /** Converts an answer to a yes or no question. */
    private static boolean yesOrNo(String answer) {
        return switch (answer.toLowerCase(Locale.ROOT)) {
            case "y", "yes" -> true;
            case "n", "no" -> false;
            default -> throw new IllegalArgumentException(answer);
        };
    }
}

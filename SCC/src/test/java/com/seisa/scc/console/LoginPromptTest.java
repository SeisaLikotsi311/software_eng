package com.seisa.scc.console;

import com.seisa.scc.auth.Account;
import com.seisa.scc.auth.LoginService;
import com.seisa.scc.auth.PasswordHasher;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Types logins into {@link LoginPrompt}. */
class LoginPromptTest {
    /** Each slash stands for Enter. The last column counts the error messages. */
    @ParameterizedTest(name = "{0} gives {1}")
    @CsvSource({
            "manager/right password,                    true,  0",
            "manager/wrong/manager/right password,      true,  1",
            "a/b/c/d/e/f/manager/right password,        false, 3",
            "manager,                                   false, 0"
    })
    void allowsThreeAttempts(String keys, boolean allowed, long errors) {
        PasswordHasher hasher = new PasswordHasher(1_000);
        Account account = new Account("manager", hasher.hash("right password".toCharArray()));
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        PrintStream out = new PrintStream(output);
        ConsoleInput input = new ConsoleInput(
                new ByteArrayInputStream((keys.replace('/', '\n') + "\n").getBytes()), out);

        boolean result = new LoginPrompt(input, out, new LoginService(account, hasher),
                input::askVisiblePassword).logIn();

        assertEquals(allowed, result);
        assertEquals(errors, output.toString().lines()
                .filter(line -> line.endsWith("Wrong username or password.")).count());
    }
}

package com.javalab.service;

import com.javalab.dto.response.CodeRunResultDto;
import com.javalab.exception.BusinessValidationException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JavaExecutionServiceTest {

    private final JavaExecutionService executionService = new JavaExecutionService();

    @Test
    void executesScratchpadWithStdinAndCapturesOutput() {
        String code = """
                import java.util.Scanner;
                public class Main {
                    public static void main(String[] args) {
                        Scanner sc = new Scanner(System.in);
                        int a = sc.nextInt();
                        int b = sc.nextInt();
                        System.out.println("Sum=" + (a + b));
                    }
                }
                """;
        CodeRunResultDto result = executionService.executeScratchpad(code, "17 25");

        assertTrue(result.success());
        assertEquals("SUCCESS", result.status());
        assertEquals("Sum=42", result.stdout().trim());
    }

    @Test
    void returnsCompileErrorWithoutLeakingTempDirectory() {
        String badCode = """
                public class Main {
                    public static void main(String[] args) {
                        System.out.println("missing semicolon")
                    }
                }
                """;
        CodeRunResultDto result = executionService.executeScratchpad(badCode, "");

        assertFalse(result.success());
        assertEquals("COMPILE_ERROR", result.status());
        assertTrue(result.stderr().contains("Main.java"));
        assertFalse(result.stderr().contains("javalab-run-"));
    }

    @Test
    void blocksRestrictedSystemAndProcessApis() {
        String dangerous = """
                public class Main {
                    public static void main(String[] args) throws Exception {
                        Runtime.getRuntime().exec("whoami");
                    }
                }
                """;
        assertThrows(BusinessValidationException.class,
                () -> executionService.executeScratchpad(dangerous, ""));
    }

    @Test
    void terminatesInfiniteLoopOnTimeout() {
        String infiniteLoop = """
                public class Main {
                    public static void main(String[] args) {
                        while (true) {}
                    }
                }
                """;
        CodeRunResultDto result = executionService.executeScratchpad(infiniteLoop, "");

        assertFalse(result.success());
        assertEquals("TIMEOUT", result.status());
        assertTrue(result.stderr().toLowerCase().contains("timed out"));
    }
}

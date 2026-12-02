package com.javalab.service;

import com.javalab.dto.response.CodeRunResultDto;
import com.javalab.exception.BusinessValidationException;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Compiles and executes user Java 21 snippets in an isolated temporary directory
 * using a bounded child JVM subprocess.
 * <p>
 * Note: For untrusted multi-tenant public internet execution, container/OS-level isolation
 * (e.g., gVisor or Firecracker microVM) is recommended on top of JVM resource limits.
 */
@Service
public class JavaExecutionService {

    private static final int COMPILE_TIMEOUT_SECONDS = 6;
    private static final int RUN_TIMEOUT_SECONDS = 3;
    private static final int MAX_OUTPUT_BYTES = 32 * 1024;
    private static final Pattern PUBLIC_CLASS_PATTERN =
            Pattern.compile("\\bpublic\\s+class\\s+([A-Za-z_][A-Za-z0-9_]*)\\b");
    private static final Pattern PACKAGE_DECL_PATTERN =
            Pattern.compile("(?m)^\\s*package\\s+");

    private static final List<String> BLOCKED_PATTERNS = List.of(
            "Runtime.getRuntime",
            "ProcessBuilder",
            "java.lang.Process",
            "System.exit",
            "System.getenv",
            "System.setProperty",
            "java.net.",
            "java.nio.file",
            "java.io.File",
            "Class.forName",
            "java.lang.reflect",
            "URLClassLoader",
            "ScriptEngine"
    );

    public CodeRunResultDto executeScratchpad(String code, String stdin) {
        validateUserCode(code);
        String mainClass = detectPublicClassName(code);
        return compileAndRun(
                MapEntry.of(mainClass + ".java", code),
                mainClass,
                stdin == null ? "" : stdin
        );
    }

    public CodeRunResultDto executeWithHarness(String solutionCode, String harnessCode) {
        validateUserCode(solutionCode);
        if (PUBLIC_CLASS_PATTERN.matcher(solutionCode).find()) {
            // Allow `public class Solution` or `class Solution`, ensuring filename matches Solution.java
            String detected = detectPublicClassName(solutionCode);
            if (!"Solution".equals(detected)) {
                throw new BusinessValidationException("DSA solutions must name the public class 'Solution'.");
            }
        }
        return compileAndRun(
                List.of(
                        new SourceFile("Solution.java", solutionCode),
                        new SourceFile("Main.java", harnessCode)
                ),
                "Main",
                ""
        );
    }

    private CodeRunResultDto compileAndRun(List<SourceFile> sources, String mainClass, String stdin) {
        String javacCmd = resolveJdkTool("javac");
        String javaCmd = resolveJdkTool("java");

        Path tempDir = null;
        try {
            tempDir = Files.createTempDirectory("javalab-run-");
            List<String> fileNames = new ArrayList<>();
            for (SourceFile src : sources) {
                Files.writeString(tempDir.resolve(src.fileName()), src.content(), StandardCharsets.UTF_8);
                fileNames.add(src.fileName());
            }

            // 1. Compile with javac
            List<String> compileCmd = new ArrayList<>();
            compileCmd.add(javacCmd);
            compileCmd.add("-encoding");
            compileCmd.add("UTF-8");
            compileCmd.addAll(fileNames);

            ProcessOutput compileOut = runProcess(compileCmd, tempDir, "", COMPILE_TIMEOUT_SECONDS);
            if (compileOut.timedOut()) {
                return new CodeRunResultDto("TIMEOUT", false, "", "Compilation timed out.", compileOut.durationMs());
            }
            if (compileOut.exitCode() != 0) {
                String cleanErrors = sanitizeCompilerOutput(compileOut.stderr(), tempDir);
                return new CodeRunResultDto("COMPILE_ERROR", false, "", cleanErrors, compileOut.durationMs());
            }

            // 2. Execute in bounded child JVM
            List<String> runCmd = List.of(
                    javaCmd,
                    "-Xmx64m",
                    "-Xms16m",
                    "-XX:TieredStopAtLevel=1",
                    "-Dfile.encoding=UTF-8",
                    "-cp",
                    ".",
                    mainClass
            );
            ProcessOutput runOut = runProcess(runCmd, tempDir, stdin, RUN_TIMEOUT_SECONDS);
            if (runOut.timedOut()) {
                return new CodeRunResultDto(
                        "TIMEOUT",
                        false,
                        runOut.stdout(),
                        "Execution timed out after " + RUN_TIMEOUT_SECONDS + " seconds (check for infinite loops).",
                        runOut.durationMs()
                );
            }
            if (runOut.exitCode() != 0) {
                return new CodeRunResultDto("RUNTIME_ERROR", false, runOut.stdout(), runOut.stderr(), runOut.durationMs());
            }
            return new CodeRunResultDto("SUCCESS", true, runOut.stdout(), runOut.stderr(), runOut.durationMs());
        } catch (IOException ex) {
            return new CodeRunResultDto("RUNTIME_ERROR", false, "", "Execution failed: " + ex.getMessage(), 0L);
        } finally {
            deleteRecursively(tempDir);
        }
    }

    private void validateUserCode(String code) {
        if (code == null || code.isBlank()) {
            throw new BusinessValidationException("Code editor cannot be empty.");
        }
        if (PACKAGE_DECL_PATTERN.matcher(code).find()) {
            throw new BusinessValidationException("Do not include a 'package' declaration in playground snippets.");
        }
        for (String blocked : BLOCKED_PATTERNS) {
            if (code.contains(blocked)) {
                throw new BusinessValidationException(
                        "Restricted API '" + blocked + "' is disabled in the JavaLab Playground.");
            }
        }
    }

    private String detectPublicClassName(String code) {
        Matcher matcher = PUBLIC_CLASS_PATTERN.matcher(code);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return "Main";
    }

    private String resolveJdkTool(String toolName) {
        boolean windows = System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
        String exeName = windows ? toolName + ".exe" : toolName;
        String javaHome = System.getProperty("java.home");
        if (javaHome != null) {
            Path candidate = Path.of(javaHome, "bin", exeName);
            if (Files.isExecutable(candidate) || Files.exists(candidate)) {
                return candidate.toAbsolutePath().toString();
            }
        }
        return exeName;
    }

    private ProcessOutput runProcess(List<String> command, Path workDir, String stdin, int timeoutSeconds)
            throws IOException {
        long start = System.nanoTime();
        ProcessBuilder pb = new ProcessBuilder(command);
        pb.directory(workDir.toFile());
        Process process = pb.start();

        if (stdin != null && !stdin.isEmpty()) {
            try (OutputStream os = process.getOutputStream()) {
                os.write(stdin.getBytes(StandardCharsets.UTF_8));
                os.flush();
            } catch (IOException ignored) {
            }
        } else {
            try {
                process.getOutputStream().close();
            } catch (IOException ignored) {
            }
        }

        ByteArrayOutputStream stdoutBuf = new ByteArrayOutputStream();
        ByteArrayOutputStream stderrBuf = new ByteArrayOutputStream();

        Thread outReader = Thread.startVirtualThread(() -> readBounded(process.getInputStream(), stdoutBuf));
        Thread errReader = Thread.startVirtualThread(() -> readBounded(process.getErrorStream(), stderrBuf));

        boolean finished;
        try {
            finished = process.waitFor(timeoutSeconds, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                process.waitFor(500, TimeUnit.MILLISECONDS);
            }
            outReader.join(1000);
            errReader.join(1000);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            process.destroyForcibly();
            finished = false;
        }

        long durationMs = (System.nanoTime() - start) / 1_000_000L;
        int exit = finished ? process.exitValue() : -1;
        return new ProcessOutput(
                exit,
                !finished,
                stdoutBuf.toString(StandardCharsets.UTF_8),
                stderrBuf.toString(StandardCharsets.UTF_8),
                durationMs
        );
    }

    private void readBounded(InputStream in, ByteArrayOutputStream target) {
        byte[] buffer = new byte[2048];
        int total = 0;
        try (in) {
            int read;
            while ((read = in.read(buffer)) != -1) {
                int remaining = MAX_OUTPUT_BYTES - total;
                if (remaining > 0) {
                    int toWrite = Math.min(read, remaining);
                    target.write(buffer, 0, toWrite);
                    total += toWrite;
                }
            }
        } catch (IOException ignored) {
        }
    }

    private String sanitizeCompilerOutput(String raw, Path tempDir) {
        if (raw == null || tempDir == null) {
            return raw == null ? "" : raw;
        }
        String prefix = tempDir.toAbsolutePath().toString();
        return raw.replace(prefix + "\\", "").replace(prefix + "/", "");
    }

    private void deleteRecursively(Path dir) {
        if (dir == null || !Files.exists(dir)) {
            return;
        }
        try (var stream = Files.walk(dir)) {
            stream.sorted(Comparator.reverseOrder())
                    .forEach(p -> {
                        try {
                            Files.deleteIfExists(p);
                        } catch (IOException ignored) {
                        }
                    });
        } catch (IOException ignored) {
        }
    }

    private record SourceFile(String fileName, String content) {
    }

    private static final class MapEntry {
        static List<SourceFile> of(String name, String content) {
            return List.of(new SourceFile(name, content));
        }
    }

    private record ProcessOutput(int exitCode, boolean timedOut, String stdout, String stderr, long durationMs) {
    }
}

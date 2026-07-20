import java.io.*;
import java.net.URI;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.zip.*;

/**
 * Source bootstrap used because the binary Gradle Wrapper JAR is intentionally not embedded
 * in this generated source package. The downloaded distribution is pinned and SHA-256 checked.
 */
public final class Bootstrap {
    private static final String VERSION = "8.13";
    private static final String URL = "https://services.gradle.org/distributions/gradle-" + VERSION + "-bin.zip";
    private static final String SHA256 = "20f1b1176237254a6fc204d8434196fa11a4cfb387567519c61556e8710aed78";

    private Bootstrap() {}

    public static void main(String[] args) throws Exception {
        Path home = Paths.get(System.getProperty("user.home"), ".gradle", "theos-wrapper", VERSION);
        Path gradleHome = home.resolve("gradle-" + VERSION);
        Path executable = gradleHome.resolve(isWindows() ? "bin/gradle.bat" : "bin/gradle");
        if (!Files.exists(executable)) {
            Files.createDirectories(home);
            Path zip = home.resolve("gradle-" + VERSION + "-bin.zip");
            if (!Files.exists(zip) || !SHA256.equalsIgnoreCase(sha256(zip))) {
                Files.deleteIfExists(zip);
                System.out.println("A transferir Gradle " + VERSION + "…");
                try (InputStream in = URI.create(URL).toURL().openStream()) {
                    Files.copy(in, zip, StandardCopyOption.REPLACE_EXISTING);
                }
            }
            String actual = sha256(zip);
            if (!SHA256.equalsIgnoreCase(actual)) {
                Files.deleteIfExists(zip);
                throw new SecurityException("Checksum inválido da distribuição Gradle: " + actual);
            }
            unzip(zip, home);
        }
        if (!isWindows() && !executable.toFile().setExecutable(true) && !Files.isExecutable(executable)) {
            throw new IOException("Não foi possível tornar o Gradle executável: " + executable);
        }
        List<String> command = new ArrayList<>();
        command.add(executable.toAbsolutePath().toString());
        command.addAll(Arrays.asList(args));
        Process process = new ProcessBuilder(command).inheritIO().start();
        System.exit(process.waitFor());
    }

    private static String sha256(Path path) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        try (InputStream input = Files.newInputStream(path)) {
            byte[] buffer = new byte[8192];
            int read;
            while ((read = input.read(buffer)) >= 0) digest.update(buffer, 0, read);
        }
        StringBuilder output = new StringBuilder();
        for (byte value : digest.digest()) output.append(String.format("%02x", value));
        return output.toString();
    }

    private static void unzip(Path zip, Path target) throws IOException {
        try (ZipInputStream input = new ZipInputStream(Files.newInputStream(zip))) {
            ZipEntry entry;
            while ((entry = input.getNextEntry()) != null) {
                Path output = target.resolve(entry.getName()).normalize();
                if (!output.startsWith(target)) throw new IOException("Entrada ZIP inválida");
                if (entry.isDirectory()) Files.createDirectories(output);
                else {
                    Files.createDirectories(output.getParent());
                    Files.copy(input, output, StandardCopyOption.REPLACE_EXISTING);
                }
                input.closeEntry();
            }
        }
    }

    private static boolean isWindows() {
        return System.getProperty("os.name").toLowerCase(Locale.ROOT).contains("win");
    }
}

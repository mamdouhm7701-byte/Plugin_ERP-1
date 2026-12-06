package SuiteSupport;

import java.nio.file.Files;
import java.nio.file.Path;

/** Resolves historical offline-contract names to their unique relocated review suite. */
final class OfflineSuitePaths {
    private OfflineSuitePaths() {}

    static Path resolve(String level) throws Exception {
        Path resources = Path.of("src/test/resources");
        Path direct = resources.resolve(level + "-testng.xml");
        if (Files.isRegularFile(direct)) return direct;
        try (var paths = Files.walk(resources.resolve("additional/internal/reviews"))) {
            var matches =
                    paths.filter(Files::isRegularFile)
                            .filter(p -> p.getFileName().toString().equals(level + "-testng.xml"))
                            .toList();
            if (matches.size() != 1)
                throw new IllegalStateException(
                        "Expected one relocated suite for " + level + ": " + matches);
            return matches.getFirst();
        }
    }
}

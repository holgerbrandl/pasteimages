package img2md;

import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.StringUtils;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public class DirCache {

    private static volatile List<String> dirs = new ArrayList<>();

    public static String[] get() {
        synchronized (DirCache.class) {
            if (dirs.isEmpty()) {
                File dirCacheFile = getCacheFile();
                if (dirCacheFile.exists()) {
                    try {
                        List<String> cacheDirs = FileUtils.readLines(dirCacheFile, Charset.defaultCharset());
                        cacheDirs = cacheDirs.stream()
                                .filter(StringUtils::isNotBlank)
                                .map(String::trim)
                                .map(DirCache::removeLastSeparator)
                                .collect(Collectors.toList());
                        dirs.addAll(cacheDirs);
                    } catch (IOException ignored) {
                        // Ignore malformed cache and fallback to default directory pattern.
                    }
                }
            }
            if (dirs.isEmpty()) {
                dirs.add(".{document_name}_images");
            }
            return dirs.toArray(new String[0]);
        }
    }


    public static synchronized void addIfNotExist(String newPath) {
        if (StringUtils.isBlank(newPath))
            return;
        newPath = removeLastSeparator(newPath);
        if (!dirs.contains(newPath)) {
            dirs.add(newPath);
            File dirCacheFile = getCacheFile();
            try {
                Path parentPath = dirCacheFile.toPath().getParent();
                if (parentPath != null) {
                    Files.createDirectories(parentPath);
                }
                FileUtils.writeLines(dirCacheFile, Arrays.asList(newPath), true);
            } catch (IOException ignored) {
                // Cache persistence failures should not block image pasting.
            }
        }
    }

    private static File getCacheFile() {
        String userHome = System.getProperty("user.home");
        String filePath = userHome + "/.pasteimages" + "/cache.txt";
        return new File(filePath);
    }


    private static String removeLastSeparator(String dir) {
        if (dir.endsWith("/")) {
            return dir.substring(0, dir.length() - 1);
        }
        return dir;
    }
}

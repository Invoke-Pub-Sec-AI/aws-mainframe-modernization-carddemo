package io.carddemo.records.cli;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.CopyOption;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;

interface FileSystemOperations {
    boolean exists(Path path, LinkOption... options);
    boolean isSymbolicLink(Path path);
    boolean isRegularFile(Path path, LinkOption... options);
    boolean isSameFile(Path first, Path second) throws IOException;
    InputStream input(Path path, OpenOption... options) throws IOException;
    OutputStream output(Path path, OpenOption... options) throws IOException;
    Path createTemp(Path directory, String prefix, FileAttribute<?>... attributes) throws IOException;
    void move(Path source, Path target, CopyOption... options) throws IOException;
    void delete(Path path) throws IOException;

    final class Default implements FileSystemOperations {
        public boolean exists(Path path, LinkOption... options) { return Files.exists(path, options); }
        public boolean isSymbolicLink(Path path) { return Files.isSymbolicLink(path); }
        public boolean isRegularFile(Path path, LinkOption... options) { return Files.isRegularFile(path, options); }
        public boolean isSameFile(Path first, Path second) throws IOException { return Files.isSameFile(first, second); }
        public InputStream input(Path path, OpenOption... options) throws IOException { return Files.newInputStream(path, options); }
        public OutputStream output(Path path, OpenOption... options) throws IOException { return Files.newOutputStream(path, options); }
        public Path createTemp(Path directory, String prefix, FileAttribute<?>... attributes) throws IOException {
            return Files.createTempFile(directory, prefix, ".tmp", attributes);
        }
        public void move(Path source, Path target, CopyOption... options) throws IOException { Files.move(source, target, options); }
        public void delete(Path path) throws IOException { Files.delete(path); }
    }
}

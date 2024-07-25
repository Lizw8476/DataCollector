package com.streamsets.datacollector.security;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.pipeline.api.Configuration;
import com.streamsets.pipeline.api.impl.Utils;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.Base64;
import java.util.Comparator;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class TempKeytabManager {
   private static final Logger LOG = LoggerFactory.getLogger(TempKeytabManager.class);
   private Path tempKeytabDir;
   private final Configuration configuration;
   private final String baseDirKey;
   private final String baseDirDefaultValue;
   private final String subdirName;
   @VisibleForTesting
   public static final Set GLOBAL_ALL_PERM = PosixFilePermissions.fromString("rwxrwxrwx");
   @VisibleForTesting
   public static final Set USER_ONLY_PERM = PosixFilePermissions.fromString("rwx------");

   public TempKeytabManager(Configuration configuration, String baseDirKey, String baseDirDefaultValue, String subdirName) throws IllegalStateException {
      this.configuration = configuration;
      this.baseDirKey = baseDirKey;
      this.baseDirDefaultValue = baseDirDefaultValue;
      this.subdirName = subdirName;
   }

   @VisibleForTesting
   public synchronized void ensureKeytabTempDir() {
      String keytabDir = this.configuration.get(this.baseDirKey, this.baseDirDefaultValue);
      Path keytabDirPath = this.keytabDirHelper(Paths.get(keytabDir, this.subdirName), GLOBAL_ALL_PERM, "top level keytab directory", true);
      Path userSpecificDirPath = this.keytabDirHelper(keytabDirPath.resolve(System.getProperty("user.name")), USER_ONLY_PERM, "user specific keytab directory", true);
      this.tempKeytabDir = userSpecificDirPath;
      String errorMsg = null;
      if (this.tempKeytabDir == null) {
         errorMsg = "tempKeytabDir was null; initialization did not complete successfully";
      } else if (!Files.exists(this.tempKeytabDir, new LinkOption[0])) {
         errorMsg = String.format("Temp keytab dir at %s doesn't exist, or isn't readable", this.tempKeytabDir.toString());
      } else if (!Files.isDirectory(this.tempKeytabDir, new LinkOption[0])) {
         errorMsg = String.format("Temp keytab dir %s exists, but isn't a directory", this.tempKeytabDir.toString());
      }

      if (errorMsg != null) {
         throw new IllegalStateException(errorMsg);
      }
   }

   public String createTempKeytabFile(String keytabContentsBase64) throws IOException, IllegalStateException {
      this.ensureKeytabTempDir();
      Utils.checkNotNull(this.tempKeytabDir, "tempKeytabDir");
      String keytabFileName = UUID.randomUUID().toString();
      Path keytabPath = this.tempKeytabDir.resolve(keytabFileName);
      if (Files.exists(keytabPath, new LinkOption[0])) {
         throw new IllegalStateException(String.format("Failed to create new file for temporary keytab at %s, since this file already existed on disk", keytabPath.toString()));
      } else {
         Files.createFile(keytabPath);
         FileOutputStream writer = new FileOutputStream(keytabPath.toFile());

         try {
            writer.write(Base64.getDecoder().decode(keytabContentsBase64));
         } catch (Throwable var8) {
            try {
               writer.close();
            } catch (Throwable var7) {
               var8.addSuppressed(var7);
            }

            throw var8;
         }

         writer.close();
         keytabPath.toFile().deleteOnExit();
         return keytabFileName;
      }
   }

   public Path getTempKeytabPath(String keytabFileName) {
      return this.tempKeytabDir.resolve(keytabFileName);
   }

   public void deleteTempKeytabFileIfExists(String keytabFileName) throws IOException {
      if (keytabFileName == null) {
         LOG.debug("deleteTempKeytabFileIfExists was called with a null keytabFileName");
      } else {
         Path keytabPath = this.tempKeytabDir.resolve(keytabFileName);
         if (!Files.exists(keytabPath, new LinkOption[0])) {
            LOG.warn("Could not delete keytab at {}; file did not exist", keytabPath.toString());
         } else {
            Files.delete(keytabPath);
         }

      }
   }

   private Path keytabDirHelper(Path path, Set permissions, String label, boolean create) {
      File dir = path.toFile();
      boolean exists = dir.exists();
      if (!exists) {
         if (create) {
            LOG.debug("Attempting to create {} directory at: {}", label, path.toString());

            try {
               Path directories = Files.createDirectories(path);
               Files.setPosixFilePermissions(path, permissions);
               return directories;
            } catch (IOException var9) {
               throw new IllegalStateException(String.format("Failed to create %s directory at %s: %s", label, path.toString(), var9.getMessage()), var9);
            }
         } else {
            return path;
         }
      } else {
         boolean isDirectory = dir.isDirectory();
         if (!isDirectory) {
            throw new IllegalStateException(String.format("%s directory is not a directory, but a file: %s", label, dir.toString()));
         } else {
            LOG.trace("{} directory already exists at: {}", label, path.toString());

            try {
               Set existingPermissions = Files.getPosixFilePermissions(path);
               if (!permissions.equals(existingPermissions)) {
                  if (LOG.isWarnEnabled()) {
                     LOG.warn("Existing permissions for temp keytab dir at {} were {}; changing them to {}", new Object[]{path.toString(), PosixFilePermissions.toString(existingPermissions), PosixFilePermissions.toString(permissions)});
                  }

                  Files.setPosixFilePermissions(path, permissions);
               }

               return path;
            } catch (IOException var10) {
               throw new RuntimeException("Failed to get existing permissions for top level keytab dir", var10);
            }
         }
      }
   }

   public void cleanUpKeytabDirectory() throws IOException {
      if (this.tempKeytabDir != null) {
         if (Files.exists(this.tempKeytabDir, new LinkOption[0]) && Files.isDirectory(this.tempKeytabDir, new LinkOption[0])) {
            Files.walk(this.tempKeytabDir).sorted(Comparator.reverseOrder()).map(Path::toFile).forEach(File::delete);
         } else {
            LOG.warn("Directory {} did not exist, or was not a directory, when attempting to clean up temp keytab directory", this.tempKeytabDir.toString());
         }
      } else {
         LOG.warn("tempKeytabDir was null; may not have been initialized");
      }

   }
}

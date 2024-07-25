package com.streamsets.stage.config.local;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.impl.Utils;
import java.io.Closeable;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

public class LocalFileAccessor implements Closeable {
   public void close() {
   }

   public File createFile(String directory, String name, byte[] data, int offset, int len) {
      Utils.checkNotNull(directory, "directory");
      Utils.checkNotNull(name, "name");
      Utils.checkNotNull(data, "arr");
      Path path = Paths.get(directory + name);

      try {
         OutputStream outputStream = Files.newOutputStream(path);

         File var8;
         try {
            outputStream.write(data, offset, len);
            var8 = new File(path.toUri());
         } catch (Throwable var11) {
            if (outputStream != null) {
               try {
                  outputStream.close();
               } catch (Throwable var10) {
                  var11.addSuppressed(var10);
               }
            }

            throw var11;
         }

         if (outputStream != null) {
            outputStream.close();
         }

         return var8;
      } catch (IOException var12) {
         throw new StageException(LocalErrors.LOCAL_01, new Object[]{var12});
      }
   }

   public void deleteFile(String stagedFile) {
      try {
         Path file = Paths.get(stagedFile);
         Files.delete(file);
      } catch (IOException var3) {
         throw new StageException(LocalErrors.LOCAL_02, new Object[]{stagedFile, var3});
      }
   }

   public List list(String prefix) {
      throw new UnsupportedOperationException();
   }
}

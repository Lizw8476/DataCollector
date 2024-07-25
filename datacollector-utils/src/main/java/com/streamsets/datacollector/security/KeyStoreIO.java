package com.streamsets.datacollector.security;

import com.streamsets.datacollector.io.TempFile;
import com.streamsets.pipeline.api.StageException;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.security.KeyStore;
import java.util.UUID;

public class KeyStoreIO {
   public static KeyStoreFile save(KeyStore keyStore) throws StageException {
      try {
         String password = UUID.randomUUID().toString();
         File file = TempFile.createFile(".jks");

         try {
            OutputStream os = new FileOutputStream(file);

            try {
               keyStore.store(os, password.toCharArray());
            } catch (Throwable var7) {
               try {
                  os.close();
               } catch (Throwable var6) {
                  var7.addSuppressed(var6);
               }

               throw var7;
            }

            os.close();
         } catch (Exception var8) {
            throw new StageException(Errors.SECURITY_004, new Object[]{var8.toString()});
         }

         return (new KeyStoreFile()).setPath(file.getAbsolutePath()).setPassword(password);
      } catch (IOException var9) {
         throw new StageException(Errors.SECURITY_005, new Object[]{var9.toString()});
      }
   }

   public static class KeyStoreFile {
      private String path;
      private String password;

      public String getPath() {
         return this.path;
      }

      public KeyStoreFile setPath(String path) {
         this.path = path;
         return this;
      }

      public String getPassword() {
         return this.password;
      }

      public KeyStoreFile setPassword(String password) {
         this.password = password;
         return this;
      }
   }
}

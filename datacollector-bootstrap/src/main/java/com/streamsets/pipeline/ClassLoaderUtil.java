package com.streamsets.pipeline;

import java.io.IOException;
import java.net.URL;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;

public class ClassLoaderUtil {
   static final String SERVICES_PREFIX = "/META-INF/services/";
   private static final String SERVICES_PREFIX_CANONICALIZED = canonicalizeClass("/META-INF/services/");
   private static final String[] EMPTY_STRING_ARRAY = new String[0];

   private ClassLoaderUtil() {
   }

   static String canonicalizeClass(String name) {
      String canonicalName;
      for(canonicalName = name.replace('/', '.'); canonicalName.startsWith("."); canonicalName = canonicalName.substring(1)) {
      }

      return canonicalName;
   }

   static String canonicalizeClassOrResource(String name) {
      String canonicalName = canonicalizeClass(name);
      if (canonicalName.startsWith(SERVICES_PREFIX_CANONICALIZED)) {
         canonicalName = canonicalName.substring(SERVICES_PREFIX_CANONICALIZED.length());
      }

      return canonicalName;
   }

   static Object checkNotNull(Object value, String name) {
      if (value == null) {
         throw new NullPointerException("Value " + name + " is null");
      } else {
         return value;
      }
   }

   static String[] getTrimmedStrings(String str) {
      if (null == str) {
         return EMPTY_STRING_ARRAY;
      } else {
         return str.isEmpty() ? EMPTY_STRING_ARRAY : str.trim().split("\\s*,\\s*");
      }
   }

   public static URL[] getJarUrlsInDirectory(String directory) {
      Path dirPath = Paths.get(directory);
      if (!dirPath.toFile().exists()) {
         throw new IllegalArgumentException(String.format("Path %s does not exist", directory));
      } else if (!dirPath.toFile().isDirectory()) {
         throw new IllegalArgumentException(String.format("Path %s is not a directory", directory));
      } else {
         List jarURLs = new LinkedList();

         try {
            DirectoryStream stream = Files.newDirectoryStream(dirPath, (path) -> {
               return path.toFile().isFile() && path.toString().toLowerCase().endsWith(".jar");
            });

            try {
               Iterator var4 = stream.iterator();

               while(var4.hasNext()) {
                  Path jar = (Path)var4.next();
                  jarURLs.add(jar.toUri().toURL());
               }
            } catch (Throwable var7) {
               if (stream != null) {
                  try {
                     stream.close();
                  } catch (Throwable var6) {
                     var7.addSuppressed(var6);
                  }
               }

               throw var7;
            }

            if (stream != null) {
               stream.close();
            }
         } catch (IOException var8) {
            throw new IllegalArgumentException(String.format("IOException attempting to traverse directory %s for jar files: %s", directory, var8.getMessage()), var8);
         }

         return (URL[])jarURLs.toArray(new URL[jarURLs.size()]);
      }
   }
}

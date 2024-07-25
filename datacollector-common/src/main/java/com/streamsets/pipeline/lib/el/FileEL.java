package com.streamsets.pipeline.lib.el;

import com.google.common.collect.Iterables;
import com.streamsets.pipeline.api.ElFunction;
import com.streamsets.pipeline.api.ElParam;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.apache.commons.io.FilenameUtils;

public class FileEL {
   private FileEL() {
   }

   @ElFunction(
      prefix = "file",
      name = "fileName",
      description = "Returns just file name from given path."
   )
   public static String fileName(@ElParam("filePath") String filePath) {
      return isEmpty(filePath) ? null : FilenameUtils.getName(filePath);
   }

   @ElFunction(
      prefix = "file",
      name = "parentPath",
      description = "Returns parent path to given file or directory. Returns path without separator (e.g. result will not end with slash)."
   )
   public static String parentPath(@ElParam("filePath") String filePath) {
      return isEmpty(filePath) ? null : FilenameUtils.getFullPathNoEndSeparator(filePath);
   }

   @ElFunction(
      prefix = "file",
      name = "fileExtension",
      description = "Returns file extension from given path (e.g. 'txt' from /path/file.txt)."
   )
   public static String fileExtension(@ElParam("filePath") String filePath) {
      return isEmpty(filePath) ? null : FilenameUtils.getExtension(filePath);
   }

   @ElFunction(
      prefix = "file",
      name = "removeExtension",
      description = "Returns path without the extension (e.g. '/path/file' from /path/file.txt)."
   )
   public static String removeExtension(@ElParam("filePath") String filePath) {
      return isEmpty(filePath) ? null : FilenameUtils.removeExtension(filePath);
   }

   @ElFunction(
      prefix = "file",
      name = "pathElement",
      description = "Returns element (directory or file name) from given index. On path /path/to/file.txt, 'path' have index 0, 'to' have index 1 and file.txt have index 2."
   )
   public static String pathElement(@ElParam("filePath") String filePath, @ElParam("index") int index) {
      if (isEmpty(filePath)) {
         return null;
      } else {
         Path[] elements = (Path[])Iterables.toArray(Paths.get(filePath), Path.class);
         if (index < 0) {
            index += elements.length;
         }

         return index >= 0 && index < elements.length ? elements[index].toString() : null;
      }
   }

   private static boolean isEmpty(String str) {
      return str == null || str.isEmpty();
   }
}

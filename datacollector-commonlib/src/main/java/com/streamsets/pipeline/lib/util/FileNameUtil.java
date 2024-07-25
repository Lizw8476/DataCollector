package com.streamsets.pipeline.lib.util;

import org.apache.commons.io.FilenameUtils;
import org.apache.commons.lang3.StringUtils;

public class FileNameUtil {
   private static final String DEFAULT_STRING = "none";

   private FileNameUtil() {
   }

   public static String getExtension(String fileName) {
      return (String)StringUtils.defaultIfBlank(FilenameUtils.getExtension(fileName), "none");
   }

   public static String getBaseName(String fileName) {
      return (String)StringUtils.defaultIfBlank(FilenameUtils.getBaseName(fileName), "none");
   }
}

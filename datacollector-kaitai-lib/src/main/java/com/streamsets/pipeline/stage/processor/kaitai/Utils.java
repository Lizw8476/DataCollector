package com.streamsets.pipeline.stage.processor.kaitai;

import io.kaitai.struct.KaitaiStruct;
import java.io.File;

public class Utils {
   public static String PATH_SEPARATOR = "/";
   public static final String KAITAI_BINARY_BASE_PACKAGE = "kaitaistruct";
   public static String KAITAI_FOLDER = "sdc_kaitai";
   public static File SYSTEM_TEMP_FOLDER = new File(System.getProperty("java.io.tmpdir"));
   public static String KAITAI_STRUCT_JAR_PATH = KaitaiStruct.class.getProtectionDomain().getCodeSource().getLocation().getPath();
   public static String KAITAI_FILE_EXTENSION = "ksy";

   public static String packageToPath(String packageName) {
      return packageName.replace(".", "/");
   }
}

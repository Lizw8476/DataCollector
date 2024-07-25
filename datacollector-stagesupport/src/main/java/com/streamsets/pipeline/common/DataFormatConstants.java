package com.streamsets.pipeline.common;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

public class DataFormatConstants {
   public static final Charset UTF8;
   public static final int MAX_OVERRUN_LIMIT;
   public static final String FILE_PATTERN_IN_ARCHIVE = "*";
   public static final int DEFAULT_STRING_BUILDER_POOL_SIZE = 50;
   public static final String MAX_RUNNERS_CONFIG_KEY = "pipeline.max.runners.count";

   private DataFormatConstants() {
   }

   static {
      UTF8 = StandardCharsets.UTF_8;
      MAX_OVERRUN_LIMIT = Integer.parseInt(System.getProperty("DataFactoryBuilder.OverRunLimit", "1048576"));
   }
}

package com.streamsets.datacollector.el;

import com.streamsets.pipeline.api.ElFunction;

public class JvmEL {
   private JvmEL() {
   }

   @ElFunction(
      prefix = "jvm",
      name = "maxMemoryMB",
      description = "JVM Maximum Heap size, in MB"
   )
   public static long jvmMaxMemoryMB() {
      return Runtime.getRuntime().maxMemory() / 1000L / 1000L;
   }
}

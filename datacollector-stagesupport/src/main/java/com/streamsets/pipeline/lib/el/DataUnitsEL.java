package com.streamsets.pipeline.lib.el;

import com.streamsets.pipeline.api.ElConstant;

public class DataUnitsEL {
   @ElConstant(
      name = "KB",
      description = "Kilobytes"
   )
   public static final int KB = 1000;
   @ElConstant(
      name = "MB",
      description = "Megabytes"
   )
   public static final int MB = 1000000;
   @ElConstant(
      name = "GB",
      description = "Gigabytes"
   )
   public static final int GB = 1000000000;
   @ElConstant(
      name = "KiB",
      description = "Kibibytes"
   )
   public static final int KiB = 1024;
   @ElConstant(
      name = "MiB",
      description = "Mebibytes"
   )
   public static final int MiB = 1048576;
   @ElConstant(
      name = "GiB",
      description = "Gibibytes"
   )
   public static final int GiB = 1073741824;

   private DataUnitsEL() {
   }
}

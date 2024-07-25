package org.apache.hadoop.util;

public class NativeCodeLoader {
   private NativeCodeLoader() {
   }

   public static boolean isNativeCodeLoaded() {
      return false;
   }

   public static boolean buildSupportsSnappy() {
      return false;
   }

   public static boolean buildSupportsOpenssl() {
      return false;
   }

   public static String getLibraryName() {
      return "<NO NATIVE LIB>";
   }
}

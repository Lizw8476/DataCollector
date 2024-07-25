package com.streamsets.pipeline.lib.datawarehouse.utils;

public class AzureDataWarehouseUtils {
   private AzureDataWarehouseUtils() {
   }

   public static String getOrDefault(String str) {
      return str != null ? str : "";
   }
}

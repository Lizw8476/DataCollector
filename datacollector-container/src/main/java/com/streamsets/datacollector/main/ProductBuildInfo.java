package com.streamsets.datacollector.main;

public class ProductBuildInfo extends BuildInfo {
   public static final String DEFAULT_PRODUCT_NAME = "sdc";
   private static final String BUILD_INFO_FILE = "%s-buildinfo.properties";
   private static final ProductBuildInfo DEFAULT_INSTANCE = new ProductBuildInfo("sdc");

   public ProductBuildInfo(String productName) {
      super(String.format("%s-buildinfo.properties", productName));
   }

   public static BuildInfo getDefault() {
      return DEFAULT_INSTANCE;
   }
}

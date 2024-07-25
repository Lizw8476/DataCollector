package com.streamsets.datacollector.bundles;

import java.io.InputStream;

public class SupportBundle {
   private final String bundleKey;
   private final String bundleName;
   private final InputStream inputStream;

   public SupportBundle(String bundleKey, String bundleName, InputStream inputStream) {
      this.bundleKey = bundleKey;
      this.bundleName = bundleName;
      this.inputStream = inputStream;
   }

   public String getBundleKey() {
      return this.bundleKey;
   }

   public String getBundleName() {
      return this.bundleName;
   }

   public InputStream getInputStream() {
      return this.inputStream;
   }
}

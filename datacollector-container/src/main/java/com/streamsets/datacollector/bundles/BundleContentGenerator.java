package com.streamsets.datacollector.bundles;

import java.io.IOException;

public interface BundleContentGenerator {
   default void init(BundleContext context) {
   }

   void generateContent(BundleContext var1, BundleWriter var2) throws IOException;

   default void destroy(BundleContext context) {
   }
}

package com.streamsets.datacollector.util;

import java.util.Collections;
import java.util.List;

public class SparkTransformerConfig {
   private final String transformerClass;
   private final List transformerParameters;

   public SparkTransformerConfig(String transformerClass, List transformerParameters) {
      this.transformerClass = transformerClass;
      this.transformerParameters = transformerParameters;
   }

   public List getTransformerParameters() {
      return Collections.unmodifiableList(this.transformerParameters);
   }

   public String getTransformerClass() {
      return this.transformerClass;
   }
}

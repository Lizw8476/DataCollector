package com.streamsets.pipeline.lib.salesforce;

import java.util.LinkedHashMap;

public abstract class ForceCollector {
   public void init() {
   }

   public abstract String addRecord(LinkedHashMap var1, int var2);

   public abstract String prepareQuery(String var1);

   public abstract boolean isDestroyed();

   public boolean isPreview() {
      return false;
   }

   public void queryCompleted() {
   }

   public boolean subscribeToStreaming() {
      return false;
   }

   public ForceRepeatQuery repeatQuery() {
      return ForceRepeatQuery.NO_REPEAT;
   }

   public String initialOffset() {
      return null;
   }
}

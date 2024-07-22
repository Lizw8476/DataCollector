package com.streamsets.pipeline.api;

public interface Configuration {
   String get(String var1, String var2);

   long get(String var1, long var2);

   int get(String var1, int var2);

   boolean get(String var1, boolean var2);
}

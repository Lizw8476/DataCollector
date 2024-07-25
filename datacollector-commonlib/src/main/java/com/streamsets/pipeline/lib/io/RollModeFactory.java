package com.streamsets.pipeline.lib.io;

public interface RollModeFactory {
   String getTokenForPattern();

   RollMode get(String var1, String var2);
}

package com.streamsets.pipeline.util;

import java.io.IOException;
import java.util.Collection;
import java.util.Map;
import java.util.concurrent.TimeUnit;

public interface SystemProcess {
   void start() throws IOException;

   void start(Map var1) throws IOException;

   String getCommand();

   boolean isAlive();

   void cleanup();

   Collection getAllOutput();

   Collection getAllError();

   Collection getOutput();

   Collection getError();

   void kill(long var1);

   int exitValue();

   boolean waitFor(long var1, TimeUnit var3);
}

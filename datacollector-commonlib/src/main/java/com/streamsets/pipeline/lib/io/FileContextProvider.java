package com.streamsets.pipeline.lib.io;

import java.io.Closeable;
import java.io.IOException;
import java.util.Map;

public interface FileContextProvider extends Closeable {
   void setOffsets(Map var1) throws IOException;

   FileContext next();

   boolean didFullLoop();

   void startNewLoop();

   Map getOffsets() throws IOException;

   Map getOffsetsLag(Map var1) throws IOException;

   Map getPendingFiles() throws IOException;

   void purge();
}

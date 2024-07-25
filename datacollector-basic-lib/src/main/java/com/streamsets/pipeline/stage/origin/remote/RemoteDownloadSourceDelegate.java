package com.streamsets.pipeline.stage.origin.remote;

import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageException;
import java.io.IOException;
import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.NavigableSet;

public interface RemoteDownloadSourceDelegate {
   String ZERO = "0";

   void initAndConnect(List var1, Source.Context var2, URI var3, String var4);

   Offset createOffset(String var1) throws IOException;

   long populateMetadata(String var1, Map var2) throws IOException;

   void queueFiles(FileQueueChecker var1, NavigableSet var2, FileFilter var3) throws IOException, StageException;

   void close() throws IOException;

   void delete(String var1) throws IOException;

   String archive(String var1) throws IOException;

   default boolean hasProcessingDelayPassed(long currentTime, long lastModified, long processingDelay) {
      return currentTime - lastModified >= processingDelay;
   }
}

package com.streamsets.pipeline.stage.executor.remote;

import com.streamsets.pipeline.stage.destination.remote.RemoteUploadTargetDelegate;
import java.io.IOException;

public interface RemoteLocationExecutorDelegate extends RemoteUploadTargetDelegate {
   void delete(String var1) throws IOException;

   boolean move(String var1, String var2, boolean var3) throws IOException;
}

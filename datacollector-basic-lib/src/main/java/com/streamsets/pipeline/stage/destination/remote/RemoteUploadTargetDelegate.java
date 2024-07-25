package com.streamsets.pipeline.stage.destination.remote;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.lib.remote.RemoteFile;
import java.io.IOException;
import java.net.URI;
import java.util.List;

public interface RemoteUploadTargetDelegate {
   void initAndConnect(List var1, Target.Context var2, URI var3);

   RemoteFile getFile(String var1) throws IOException;

   void verifyAndReconnect() throws StageException;

   void close() throws IOException;
}

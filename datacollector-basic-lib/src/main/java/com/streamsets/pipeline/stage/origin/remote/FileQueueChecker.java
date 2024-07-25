package com.streamsets.pipeline.stage.origin.remote;

import com.streamsets.pipeline.lib.remote.RemoteFile;

interface FileQueueChecker {
   boolean shouldQueue(RemoteFile var1);
}

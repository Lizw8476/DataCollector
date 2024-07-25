package com.streamsets.datacollector.blobstore;

import com.streamsets.datacollector.task.Task;
import com.streamsets.pipeline.api.BlobStore;
import com.streamsets.pipeline.api.StageException;
import java.util.Set;

public interface BlobStoreTask extends Task, BlobStore {
   Set listNamespaces();

   Set listObjects(String var1);

   String retrieveContentFileName(String var1, String var2, long var3) throws StageException;
}

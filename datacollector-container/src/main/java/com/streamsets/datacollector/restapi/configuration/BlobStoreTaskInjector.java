package com.streamsets.datacollector.restapi.configuration;

import com.streamsets.datacollector.blobstore.BlobStoreTask;
import javax.inject.Inject;
import javax.servlet.http.HttpServletRequest;
import org.glassfish.hk2.api.Factory;

public class BlobStoreTaskInjector implements Factory<BlobStoreTask> {
   public static final String BLOB_STORE_TASK = "blob-store-task";
   private BlobStoreTask blobStoreTask;

   @Inject
   public BlobStoreTaskInjector(HttpServletRequest request) {
      this.blobStoreTask = (BlobStoreTask)request.getServletContext().getAttribute("blob-store-task");
   }

   public BlobStoreTask provide() {
      return this.blobStoreTask;
   }

   public void dispose(BlobStoreTask task) {
   }
}

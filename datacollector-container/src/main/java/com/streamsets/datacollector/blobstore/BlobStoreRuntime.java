package com.streamsets.datacollector.blobstore;

import com.streamsets.datacollector.util.LambdaUtil;
import com.streamsets.pipeline.api.BlobStore;
import com.streamsets.pipeline.api.StageException;
import java.util.Set;

public class BlobStoreRuntime implements BlobStore {
   private ClassLoader cl;
   private BlobStore delegate;

   public BlobStoreRuntime(ClassLoader cl, BlobStore delegate) {
      this.cl = cl;
      this.delegate = delegate;
   }

   public void store(String namespace, String id, long version, String content) throws StageException {
      LambdaUtil.privilegedWithClassLoader(this.cl, StageException.class, () -> {
         this.delegate.store(namespace, id, version, content);
         return null;
      });
   }

   public long latestVersion(String namespace, String id) throws StageException {
      return (Long)LambdaUtil.privilegedWithClassLoader(this.cl, StageException.class, () -> {
         return this.delegate.latestVersion(namespace, id);
      });
   }

   public boolean exists(String namespace, String id) {
      return (Boolean)LambdaUtil.privilegedWithClassLoader(this.cl, () -> {
         return this.delegate.exists(namespace, id);
      });
   }

   public boolean exists(String namespace, String id, long version) {
      return (Boolean)LambdaUtil.privilegedWithClassLoader(this.cl, () -> {
         return this.delegate.exists(namespace, id, version);
      });
   }

   public Set allVersions(String namespace, String id) {
      return (Set)LambdaUtil.privilegedWithClassLoader(this.cl, () -> {
         return this.delegate.allVersions(namespace, id);
      });
   }

   public String retrieve(String namespace, String id, long version) throws StageException {
      return (String)LambdaUtil.privilegedWithClassLoader(this.cl, StageException.class, () -> {
         return this.delegate.retrieve(namespace, id, version);
      });
   }

   public BlobStore.VersionedContent retrieveLatest(String namespace, String id) throws StageException {
      return (BlobStore.VersionedContent)LambdaUtil.privilegedWithClassLoader(this.cl, StageException.class, () -> {
         return this.delegate.retrieveLatest(namespace, id);
      });
   }

   public void delete(String namespace, String id, long version) throws StageException {
      LambdaUtil.privilegedWithClassLoader(this.cl, StageException.class, () -> {
         this.delegate.delete(namespace, id, version);
         return null;
      });
   }

   public void deleteAllVersions(String namespace, String id) throws StageException {
      LambdaUtil.privilegedWithClassLoader(this.cl, StageException.class, () -> {
         this.delegate.deleteAllVersions(namespace, id);
         return null;
      });
   }
}

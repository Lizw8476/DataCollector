package com.streamsets.datacollector.blobstore;

import com.fasterxml.jackson.annotation.PropertyAccessor;
import com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.annotations.VisibleForTesting;
import com.google.common.base.Preconditions;
import com.streamsets.datacollector.blobstore.meta.BlobStoreMetadata;
import com.streamsets.datacollector.blobstore.meta.NamespaceMetadata;
import com.streamsets.datacollector.blobstore.meta.ObjectMetadata;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.task.AbstractTask;
import com.streamsets.pipeline.api.BlobStore;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.impl.Utils;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.Collections;
import java.util.Iterator;
import java.util.Set;
import java.util.UUID;
import javax.inject.Inject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class BlobStoreTaskImpl extends AbstractTask implements BlobStoreTask {
   private static final Logger LOG = LoggerFactory.getLogger(BlobStoreTaskImpl.class);
   private static final String BASE_DIR = "blobstore";
   private static final String METADATA_FILE = "metadata.json";
   private static final String NEW_METADATA_FILE = "updated.metadata.json";
   private static final ObjectMapper jsonMapper = new ObjectMapper();
   private final RuntimeInfo runtimeInfo;
   private Path baseDir;
   @VisibleForTesting
   Path metadataFile;
   @VisibleForTesting
   Path newMetadataFile;
   private BlobStoreMetadata metadata;

   @Inject
   public BlobStoreTaskImpl(RuntimeInfo runtimeInfo) {
      super("Blob Store Task");
      this.runtimeInfo = runtimeInfo;
   }

   public void initTask() {
      this.baseDir = Paths.get(this.runtimeInfo.getDataDir(), "blobstore");
      this.metadataFile = this.baseDir.resolve("metadata.json");
      this.newMetadataFile = this.baseDir.resolve("updated.metadata.json");
      if (!Files.exists(this.baseDir, new LinkOption[0])) {
         this.initializeFreshInstall();
      } else {
         this.initializeFromDisk();
      }

   }

   private void initializeFreshInstall() {
      try {
         Files.createDirectories(this.baseDir);
      } catch (IOException var3) {
         throw new RuntimeException(Utils.format("Could not create directory '{}'", new Object[]{this.baseDir}), var3);
      }

      this.metadata = new BlobStoreMetadata();

      try {
         this.saveMetadata();
      } catch (StageException var2) {
         throw new RuntimeException(Utils.format("Can't initialize blob store: {}", new Object[]{var2.toString()}), var2);
      }
   }

   private void initializeFromDisk() {
      try {
         if (Files.exists(this.metadataFile, new LinkOption[0])) {
            this.metadata = this.loadMetadata();
            if (Files.exists(this.newMetadataFile, new LinkOption[0])) {
               LOG.error("Old temporary file already exists, using older state and dropping new state");
               Files.delete(this.newMetadataFile);
            }
         } else {
            if (!Files.exists(this.newMetadataFile, new LinkOption[0])) {
               throw new StageException(BlobStoreError.BLOB_STORE_0013, new Object[0]);
            }

            LOG.error("Missing primary metadata file, recovering new state");
            Files.move(this.newMetadataFile, this.metadataFile);
            this.metadata = this.loadMetadata();
         }

         LOG.debug("Loaded blob store metadata of version {} with {} namespaces", this.metadata.getVersion(), this.metadata.getNamespaces().size());
      } catch (IOException | StageException var2) {
         throw new RuntimeException(Utils.format("Can't initialize blob store: {}", new Object[]{var2.toString()}), var2);
      }
   }

   public synchronized void store(String namespace, String id, long version, String content) throws StageException {
      LOG.debug("Store on namespace={}, id={}, version={}", new Object[]{namespace, id, version});
      Preconditions.checkArgument(BlobStore.VALID_NAMESPACE_PATTERN.matcher(namespace).matches());
      Preconditions.checkArgument(BlobStore.VALID_ID_PATTERN.matcher(id).matches());
      ObjectMetadata objectMetadata = this.metadata.getOrCreateNamespace(namespace).getOrCreateObject(id);
      if (objectMetadata.containsVersion(version)) {
         throw new StageException(BlobStoreError.BLOB_STORE_0003, new Object[]{namespace, id, version});
      } else {
         String contentFile = namespace + UUID.randomUUID().toString() + ".content";

         try {
            Files.write(this.baseDir.resolve(contentFile), content.getBytes(), new OpenOption[0]);
         } catch (IOException var9) {
            throw new StageException(BlobStoreError.BLOB_STORE_0004, new Object[]{var9.toString(), var9});
         }

         objectMetadata.createContent(version, contentFile);
         this.saveMetadata();
      }
   }

   public synchronized long latestVersion(String namespace, String id) throws StageException {
      return this.getObjectDieIfNotExists(namespace, id).latestVersion();
   }

   public synchronized boolean exists(String namespace, String id) {
      ObjectMetadata objectMetadata = this.getObject(namespace, id);
      return objectMetadata != null;
   }

   public synchronized boolean exists(String namespace, String id, long version) {
      ObjectMetadata objectMetadata = this.getObject(namespace, id);
      return objectMetadata == null ? false : objectMetadata.containsVersion(version);
   }

   public synchronized Set allVersions(String namespace, String id) {
      ObjectMetadata objectMetadata = this.getObject(namespace, id);
      return objectMetadata == null ? Collections.emptySet() : objectMetadata.allVersions();
   }

   public synchronized String retrieve(String namespace, String id, long version) throws StageException {
      LOG.debug("Retrieve on namespace={}, id={}, version={}", new Object[]{namespace, id, version});
      ObjectMetadata objectMetadata = this.getObjectDieIfNotExists(namespace, id);
      if (!objectMetadata.containsVersion(version)) {
         throw new StageException(BlobStoreError.BLOB_STORE_0007, new Object[]{namespace, id, version});
      } else {
         return this.loadContentFromDrive(objectMetadata.uuidForVersion(version));
      }
   }

   public synchronized BlobStore.VersionedContent retrieveLatest(String namespace, String id) throws StageException {
      ObjectMetadata objectMetadata = this.getObject(namespace, id);
      if (objectMetadata == null) {
         return null;
      } else {
         long version = objectMetadata.latestVersion();
         return new VersionedContentImpl(version, this.loadContentFromDrive(objectMetadata.uuidForVersion(version)));
      }
   }

   private String loadContentFromDrive(String objectUuid) throws StageException {
      try {
         return new String(Files.readAllBytes(this.baseDir.resolve(objectUuid)));
      } catch (IOException var3) {
         throw new StageException(BlobStoreError.BLOB_STORE_0008, new Object[]{var3.toString(), var3});
      }
   }

   public synchronized void delete(String namespace, String id, long version) throws StageException {
      LOG.debug("Delete on namespace={}, id={}, version={}", new Object[]{namespace, id, version});
      ObjectMetadata objectMetadata = this.getObjectDieIfNotExists(namespace, id);
      if (!objectMetadata.containsVersion(version)) {
         throw new StageException(BlobStoreError.BLOB_STORE_0007, new Object[]{namespace, id, version});
      } else {
         String uuid = objectMetadata.uuidForVersion(version);
         objectMetadata.removeVersion(version);

         try {
            Files.delete(this.baseDir.resolve(uuid));
         } catch (IOException var8) {
            throw new StageException(BlobStoreError.BLOB_STORE_0008, new Object[]{var8.toString(), var8});
         }

         NamespaceMetadata namespaceMetadata = this.metadata.getNamespace(namespace);
         if (objectMetadata.isEmpty()) {
            namespaceMetadata.removeObject(id);
         }

         if (namespaceMetadata.isEmpty()) {
            this.metadata.removeNamespace(namespace);
         }

         this.saveMetadata();
      }
   }

   public void deleteAllVersions(String namespace, String id) throws StageException {
      Iterator var3 = this.allVersions(namespace, id).iterator();

      while(var3.hasNext()) {
         long version = (Long)var3.next();
         this.delete(namespace, id, version);
      }

   }

   private synchronized void saveMetadata() throws StageException {
      if (Files.exists(this.newMetadataFile, new LinkOption[0])) {
         throw new StageException(BlobStoreError.BLOB_STORE_0010, new Object[0]);
      } else {
         try {
            OutputStream os = Files.newOutputStream(this.newMetadataFile, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);

            try {
               jsonMapper.writeValue(os, this.metadata);
            } catch (Throwable var6) {
               if (os != null) {
                  try {
                     os.close();
                  } catch (Throwable var4) {
                     var6.addSuppressed(var4);
                  }
               }

               throw var6;
            }

            if (os != null) {
               os.close();
            }
         } catch (IOException var7) {
            throw new StageException(BlobStoreError.BLOB_STORE_0001, new Object[]{var7.toString(), var7});
         }

         try {
            if (Files.exists(this.metadataFile, new LinkOption[0])) {
               Files.delete(this.metadataFile);
            }
         } catch (IOException var8) {
            throw new StageException(BlobStoreError.BLOB_STORE_0011, new Object[]{var8.toString(), var8});
         }

         try {
            Files.move(this.newMetadataFile, this.metadataFile);
         } catch (IOException var5) {
            throw new StageException(BlobStoreError.BLOB_STORE_0012, new Object[]{var5.toString(), var5});
         }
      }
   }

   private BlobStoreMetadata loadMetadata() throws StageException {
      try {
         InputStream is = Files.newInputStream(this.metadataFile);

         BlobStoreMetadata var2;
         try {
            var2 = (BlobStoreMetadata)jsonMapper.readValue(is, BlobStoreMetadata.class);
         } catch (Throwable var5) {
            if (is != null) {
               try {
                  is.close();
               } catch (Throwable var4) {
                  var5.addSuppressed(var4);
               }
            }

            throw var5;
         }

         if (is != null) {
            is.close();
         }

         return var2;
      } catch (IOException var6) {
         throw new StageException(BlobStoreError.BLOB_STORE_0001, new Object[]{var6.toString(), var6});
      }
   }

   private ObjectMetadata getObject(String namespace, String id) {
      NamespaceMetadata namespaceMetadata = this.metadata.getNamespace(namespace);
      return namespaceMetadata == null ? null : namespaceMetadata.getObject(id);
   }

   private ObjectMetadata getObjectDieIfNotExists(String namespace, String id) throws StageException {
      NamespaceMetadata namespaceMetadata = this.metadata.getNamespace(namespace);
      if (namespaceMetadata == null) {
         throw new StageException(BlobStoreError.BLOB_STORE_0005, new Object[]{namespace});
      } else {
         ObjectMetadata objectMetadata = namespaceMetadata.getObject(id);
         if (objectMetadata == null) {
            throw new StageException(BlobStoreError.BLOB_STORE_0006, new Object[]{namespace, id});
         } else {
            return objectMetadata;
         }
      }
   }

   public Set listNamespaces() {
      return Collections.unmodifiableSet(this.metadata.getNamespaces().keySet());
   }

   public Set listObjects(String namespace) {
      NamespaceMetadata namespaceMetadata = this.metadata.getNamespace(namespace);
      return namespaceMetadata == null ? Collections.emptySet() : Collections.unmodifiableSet(namespaceMetadata.getObjects().keySet());
   }

   public String retrieveContentFileName(String namespace, String id, long version) throws StageException {
      LOG.debug("Retrieve content file name on namespace={}, id={}, version={}", new Object[]{namespace, id, version});
      ObjectMetadata objectMetadata = this.getObjectDieIfNotExists(namespace, id);
      if (!objectMetadata.containsVersion(version)) {
         throw new StageException(BlobStoreError.BLOB_STORE_0007, new Object[]{namespace, id, version});
      } else {
         return objectMetadata.uuidForVersion(version);
      }
   }

   static {
      jsonMapper.setVisibility(PropertyAccessor.FIELD, Visibility.ANY);
   }

   private static class VersionedContentImpl implements BlobStore.VersionedContent {
      long version;
      String content;

      VersionedContentImpl(long version, String content) {
         this.version = version;
         this.content = content;
      }

      public long version() {
         return this.version;
      }

      public String content() {
         return this.content;
      }
   }
}

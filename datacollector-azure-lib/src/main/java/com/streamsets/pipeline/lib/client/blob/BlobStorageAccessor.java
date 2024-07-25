package com.streamsets.pipeline.lib.client.blob;

import com.azure.core.http.rest.PagedIterable;
import com.azure.core.http.rest.PagedResponse;
import com.azure.storage.blob.BlobClient;
import com.azure.storage.blob.BlobServiceClient;
import com.azure.storage.blob.models.BlobItem;
import com.azure.storage.blob.models.BlobItemProperties;
import com.azure.storage.blob.models.BlobRange;
import com.azure.storage.blob.models.BlobStorageException;
import com.azure.storage.blob.models.ListBlobsOptions;
import com.azure.storage.blob.models.PageRange;
import com.azure.storage.blob.options.BlobInputStreamOptions;
import com.azure.storage.blob.specialized.AppendBlobClient;
import com.azure.storage.blob.specialized.BlobLeaseClient;
import com.azure.storage.blob.specialized.BlobLeaseClientBuilder;
import com.azure.storage.blob.specialized.BlockBlobClient;
import com.azure.storage.blob.specialized.PageBlobClient;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.client.Errors;
import com.streamsets.pipeline.lib.dirspooler.client.ArchivingOption;
import com.streamsets.pipeline.lib.dirspooler.client.SpoolerClient;
import com.streamsets.pipeline.lib.dirspooler.client.SpoolerClientObject;
import com.streamsets.pipeline.lib.dirspooler.client.accessor.ClientAccessor;
import com.streamsets.pipeline.lib.dirspooler.client.offset.SpoolerOffset;
import com.streamsets.pipeline.stage.conf.connection.BlobStorageConnection;
import java.io.BufferedOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class BlobStorageAccessor implements ClientAccessor {
   private static final Logger LOG = LoggerFactory.getLogger(BlobStorageAccessor.class);
   private final BlobStorageConnection connection;
   private final String container;
   private final String commonPrefix;
   private final String prefixPattern;
   private final int maxResultsPerPage;
   private final long timeout;
   private final long fileProcessingDelay;
   private final boolean ignoreEmptyBlobs;
   private BlobServiceClient client;

   public static Builder builder() {
      return new Builder();
   }

   private BlobStorageAccessor(BlobStorageConnection connection, String container, String commonPrefix, String prefixPattern, int maxResultsPerPage, long timeout, long fileProcessingDelay, boolean ignoreEmptyBlobs) {
      this.connection = connection;
      this.container = container;
      this.commonPrefix = commonPrefix;
      this.prefixPattern = prefixPattern;
      this.maxResultsPerPage = maxResultsPerPage;
      this.timeout = timeout;
      this.fileProcessingDelay = fileProcessingDelay;
      this.ignoreEmptyBlobs = ignoreEmptyBlobs;
   }

   public void init(Stage.Context context, List issues) {
      try {
         this.client = this.connection.createBlobServiceClient();
      } catch (Exception var4) {
         LOG.error(Errors.ADLS_00.getMessage(), var4);
         issues.add(context.createConfigIssue("AZURE", "conf.connection", Errors.ADLS_00, new Object[]{var4}));
      }

      if (issues.isEmpty()) {
         this.validateLocation(context, issues, this.container, "AZURE", "conf.connection.storageContainer");
      }

   }

   public void validateLocation(Stage.Context context, List issues, String container, String configGroup, String configName) {
      try {
         if (!this.client.getBlobContainerClient(container).exists()) {
            LOG.error(Errors.ADLS_01.getMessage(), container, "container not found");
            issues.add(context.createConfigIssue(configGroup, configName, Errors.ADLS_01, new Object[]{container, "container not found"}));
         }
      } catch (Exception var7) {
         LOG.error(Errors.ADLS_01.getMessage(), container, var7);
         issues.add(context.createConfigIssue(configGroup, configName, Errors.ADLS_01, new Object[]{container, var7}));
      }

   }

   public void validatePath(Stage.Context context, List issues, String path, String configGroup, String configName) {
   }

   public String getClientName() {
      return "Blob Storage";
   }

   public String getClientLocation() {
      return this.container;
   }

   public boolean objectExists(String objectKey) {
      return this.client.getBlobContainerClient(this.container).getBlobClient(objectKey).exists();
   }

   public String getDelimiter() {
      return "/";
   }

   public String getCommonPrefix() {
      return this.commonPrefix;
   }

   public String getPrefixPattern() {
      return this.prefixPattern;
   }

   public Map generateMetadata(String objectKey) {
      return new HashMap();
   }

   public Map generateCustomMetadata(String objectKey) {
      return new HashMap();
   }

   public Date getLastModified(String objectKey) {
      return new Date(this.client.getBlobContainerClient(this.container).getBlobClient(objectKey).getProperties().getLastModified().toInstant().toEpochMilli());
   }

   public String getETag(String objectKey) {
      return this.client.getBlobContainerClient(this.container).getBlobClient(objectKey).getProperties().getETag();
   }

   public long getSize(String objectKey) {
      return this.client.getBlobContainerClient(this.container).getBlobClient(objectKey).getProperties().getBlobSize();
   }

   public void spool(SpoolerClient spoolerClient) {
      LOG.info("Starting discovery process for objects in '{}'", this.container);
      switch (spoolerClient.getObjectOrdering()) {
         case LEXICOGRAPHICAL:
            this.lexicographicalSpool(spoolerClient);
            break;
         case TIMESTAMP:
            this.timestampSpool(spoolerClient);
            break;
         default:
            throw new StageException(Errors.ADLS_06, new Object[]{spoolerClient.getObjectOrdering()});
      }

      LOG.info("Finished discovery process for objects in '{}'", this.container);
   }

   public void lexicographicalSpool(SpoolerClient spoolerClient) {
      long currentTime = Instant.now().toEpochMilli();
      PagedIterable pagedIterable = this.client.getBlobContainerClient(this.container).listBlobs(this.getListOptions(), this.getTimeout());
      String currentToken = this.getInitialContinuationToken(spoolerClient, pagedIterable);
      Iterable response = pagedIterable.iterableByPage(currentToken);

      String nextToken;
      for(Iterator var7 = response.iterator(); var7.hasNext(); currentToken = nextToken) {
         PagedResponse filePage = (PagedResponse)var7.next();
         LOG.info("Retrieved item page with '{}' elements. Enqueuing...", filePage.getElements().stream().count());
         nextToken = null;

         for(Iterator var10 = filePage.getElements().iterator(); var10.hasNext(); nextToken = (String)filePage.getContinuationToken()) {
            BlobItem item = (BlobItem)var10.next();
            if (this.isItemAllowed(item, currentTime)) {
               spoolerClient.enqueueObject(this.create(item, currentToken));
            }
         }
      }

   }

   public void timestampSpool(SpoolerClient spoolerClient) {
      long currentTime = Instant.now().toEpochMilli();
      PagedIterable pagedIterable = this.client.getBlobContainerClient(this.container).listBlobs(this.getListOptions(), this.getTimeout());
      Iterable response = pagedIterable.iterableByPage(null);
      TreeSet timeSortedObjects = new TreeSet(Comparator.comparing(SpoolerClientObject::getLastModified).thenComparing(SpoolerClientObject::getKey));
      Iterator var7 = response.iterator();

      while(var7.hasNext()) {
         PagedResponse filePage = (PagedResponse)var7.next();
         LOG.info("Retrieved item page with '{}' elements. Generating timestamp-sorted list...", filePage.getElements().stream().count());
         Iterator var9 = filePage.getElements().iterator();

         while(var9.hasNext()) {
            BlobItem item = (BlobItem)var9.next();
            if (this.isItemAllowed(item, currentTime)) {
               timeSortedObjects.add(this.create(item, null));
            }
         }
      }

      LOG.info("Timestamp-sorted list generated with '{}' elements. Enqueuing...", timeSortedObjects.size());
      var7 = timeSortedObjects.iterator();

      while(var7.hasNext()) {
         SpoolerClientObject object = (SpoolerClientObject)var7.next();
         spoolerClient.enqueueObject(object);
      }

   }

   private boolean isItemAllowed(BlobItem item, long currentTime) {
      long lastModified = item.getProperties().getLastModified().toInstant().toEpochMilli();
      if (this.ignoreEmptyBlobs && this.isBlobEmpty(item)) {
         LOG.debug("Ignoring object '{}' as its blob size is 0", item.getName());
         return false;
      } else if (!this.hasProcessingDelayPassed(currentTime, lastModified)) {
         LOG.debug("Ignoring object '{}' with last modified timestamp {} ms as the processing delay of {} ms has not been reached - elapsed time is {} ms", new Object[]{item.getName(), lastModified, this.fileProcessingDelay, currentTime - lastModified});
         return false;
      } else {
         LOG.debug("Object '{}' with eTag '{}' and last modified timestamp {} ms is allowed", new Object[]{item.getName(), item.getProperties().getETag(), lastModified});
         return true;
      }
   }

   private ListBlobsOptions getListOptions() {
      return (new ListBlobsOptions()).setPrefix(this.commonPrefix).setMaxResultsPerPage(this.maxResultsPerPage);
   }

   private boolean hasProcessingDelayPassed(long currentTime, long lastModified) {
      return currentTime - lastModified >= this.fileProcessingDelay;
   }

   private Duration getTimeout() {
      return this.timeout < 0L ? null : Duration.ofMillis(this.timeout);
   }

   private boolean isBlobEmpty(BlobItem item) {
      return item.getProperties().getContentLength().equals(0L);
   }

   private String getInitialContinuationToken(SpoolerClient spooler, PagedIterable pagedIterable) {
      String token = null;
      SpoolerOffset offset = spooler.getQueueOffset();
      if (offset != null && offset.getMetadata() != null) {
         token = (String)offset.getMetadata().get("continuationToken");
      }

      try {
         if (pagedIterable.iterableByPage(token).iterator().hasNext()) {
            LOG.info("Initial continuation token is '{}'", token);
         }
      } catch (BlobStorageException var6) {
         LOG.info("Invalid continuation token found '{}'. Exception was: ", token, var6);
         token = null;
      }

      return token;
   }

   public InputStream getObjectContent(String objectKey) {
      return this.getObjectContent(objectKey, -1L);
   }

   public InputStream getObjectContent(String objectKey, long range) {
      LOG.debug("Getting input-stream content for object '{}' in container '{}' with range '{}'", new Object[]{objectKey, this.container, range > 0L ? range : "complete"});

      try {
         BlobInputStreamOptions options = new BlobInputStreamOptions();
         if (range > 0L) {
            BlobRange blobRange = new BlobRange(0L, range);
            options.setRange(blobRange);
         }

         BlockBlobClient blobClient = this.client.getBlobContainerClient(this.container).getBlobClient(objectKey).getBlockBlobClient();
         return blobClient.openInputStream(options);
      } catch (Exception var6) {
         LOG.error(Errors.ADLS_02.getMessage(), new Object[]{objectKey, this.container, var6});
         throw new StageException(Errors.ADLS_02, new Object[]{objectKey, this.container, var6});
      }
   }

   public void copyObject(String objectKey, String newContainer, String newPrefix) {
      LOG.debug("Copy object with key '{}' from container '{}' to container '{}' with new prefix '{}' using Move and Delete.", new Object[]{objectKey, this.container, newContainer, newPrefix});
      BlobLeaseClient lease = null;

      try {
         newPrefix = newPrefix + (newPrefix.endsWith(this.getDelimiter()) ? "" : this.getDelimiter());
         String newObjectKey = newPrefix + this.getDelimiter() + objectKey.replace(this.getCommonPrefix(), "");
         BlobClient fileClient = this.client.getBlobContainerClient(this.container).getBlobClient(objectKey);
         BlobClient destFile = this.client.getBlobContainerClient(newContainer).getBlobClient(newObjectKey);
         lease = (new BlobLeaseClientBuilder()).blobClient(fileClient).buildClient();
         lease.acquireLease(-1);
         destFile.copyFromUrl(fileClient.getBlobUrl());
      } catch (Exception var11) {
         LOG.error(Errors.ADLS_10.getMessage(), new Object[]{objectKey, this.container, newContainer, newPrefix, var11});
         throw new StageException(Errors.ADLS_10, new Object[]{objectKey, this.container, newContainer, newPrefix, var11});
      } finally {
         if (lease != null) {
            lease.breakLease();
         }

      }

   }

   public void moveObject(String objectKey, String newContainer, String newPrefix) {
      LOG.debug("Move object with key '{}' from container '{}' to container '{}' with new prefix '{}'", new Object[]{objectKey, this.container, newContainer, newPrefix});

      try {
         this.copyObject(objectKey, newContainer, newPrefix);
         this.deleteObject(objectKey);
      } catch (Exception var5) {
         LOG.error(Errors.ADLS_11.getMessage(), new Object[]{objectKey, this.container, newContainer, newPrefix, var5});
         throw new StageException(Errors.ADLS_11, new Object[]{objectKey, this.container, newContainer, newPrefix, var5});
      }
   }

   public void deleteObject(String objectKey) {
      LOG.debug("Delete object with key '{}' from container '{}'", objectKey, this.container);

      try {
         this.client.getBlobContainerClient(this.container).getBlobClient(objectKey).delete();
      } catch (Exception var3) {
         LOG.error(Errors.ADLS_12.getMessage(), new Object[]{objectKey, this.container, var3});
         throw new StageException(Errors.ADLS_12, new Object[]{objectKey, this.container, var3});
      }
   }

   public OutputStream setObjectContent(String objectKey, boolean overwrite) {
      try {
         return new BufferedOutputStream(this.client.getBlobContainerClient(this.container).getBlobClient(objectKey).getBlockBlobClient().getBlobOutputStream(overwrite));
      } catch (Exception var4) {
         throw new StageException(Errors.ADLS_13, new Object[]{objectKey, this.container, var4.getMessage(), var4});
      }
   }

   public OutputStream appendObjectContent(String objectKey, boolean overwrite) {
      try {
         AppendBlobClient appendBlobClient = this.client.getBlobContainerClient(this.container).getBlobClient(objectKey).getAppendBlobClient();
         appendBlobClient.createIfNotExists();
         return new BufferedOutputStream(appendBlobClient.getBlobOutputStream(overwrite));
      } catch (Exception var4) {
         throw new StageException(Errors.ADLS_13, new Object[]{objectKey, this.container, var4.getMessage(), var4});
      }
   }

   public OutputStream pageObjectContent(String objectKey, boolean overwrite, long totalSize, long start, long end) {
      PageBlobClient pageBlobClient;
      try {
         pageBlobClient = this.client.getBlobContainerClient(this.container).getBlobClient(objectKey).getPageBlobClient();
         if (!pageBlobClient.exists() || overwrite) {
            pageBlobClient.create(totalSize, overwrite);
         }
      } catch (IllegalArgumentException var12) {
         throw new StageException(Errors.ADLS_15, new Object[]{objectKey, this.container, var12});
      }

      try {
         return new PageOutputStream(pageBlobClient.getBlobOutputStream((new PageRange()).setStart(start).setEnd(end)));
      } catch (Exception var11) {
         throw new StageException(Errors.ADLS_13, new Object[]{objectKey, this.container, var11.getMessage(), var11});
      }
   }

   public void archiveObject(String objectKey, String newObjectContainer, String newObjectPrefix, ArchivingOption archivingOption) {
      if (StringUtils.isEmpty(newObjectContainer)) {
         newObjectContainer = this.container;
      }

      if (this.container.equals(newObjectContainer) && StringUtils.isEmpty(newObjectPrefix)) {
         LOG.warn("Post-processing '{}' operation for blob was not performed. New location specified is the same as the current location. Blob container: {}; Blob key: {}.", new Object[]{archivingOption.getLabel(), this.container, objectKey});
      } else {
         switch (archivingOption) {
            case MOVE_TO:
               this.moveObject(objectKey, newObjectContainer, newObjectPrefix);
               break;
            case COPY_TO:
               this.copyObject(objectKey, newObjectContainer, newObjectPrefix);
               break;
            default:
               throw new StageException(Errors.ADLS_07, new Object[]{archivingOption.getLabel()});
         }
      }

   }

   private SpoolerClientObject create(BlobItem blob, String continuationToken) {
      SpoolerClientObject object = new SpoolerClientObject(blob.getName(), this.container, blob.getProperties().getContentLength(), new Date(blob.getProperties().getLastModified().toInstant().toEpochMilli()), blob.getProperties().getETag(), false);
      object.addMetadata(this.generateInitialMetadata(blob));
      object.addCustomMetadata(this.generateInitialCustomMetadata(blob, continuationToken));
      return object;
   }

   private Map generateInitialMetadata(BlobItem blob) {
      Map metadata = new HashMap();
      BlobItemProperties properties = blob.getProperties();
      metadata.put("Creation-Time", properties.getCreationTime());
      metadata.put("Last-Modified", properties.getLastModified());
      metadata.put("Etag", properties.getETag());
      metadata.put("Content-Length", properties.getContentLength());
      metadata.put("Content-Type", properties.getContentType());
      metadata.put("Content-Encoding", properties.getContentEncoding());
      metadata.put("Content-Language", properties.getContentLanguage());
      metadata.put("Content-MD5", properties.getContentMd5());
      metadata.put("Content-Disposition", properties.getContentDisposition());
      metadata.put("Cache-Control", properties.getCacheControl());
      metadata.put("x-ms-blob-sequence-number", properties.getBlobSequenceNumber());
      metadata.put("BlobType", properties.getBlobType());
      metadata.put("LastAccessTime", properties.getLastAccessedTime());
      if (blob.getMetadata() != null) {
         metadata.putAll(blob.getMetadata());
      }

      return metadata;
   }

   private Map generateInitialCustomMetadata(BlobItem blob, String continuationToken) {
      Map metadata = new HashMap();
      BlobItemProperties properties = blob.getProperties();
      String name = blob.getName();
      metadata.put("container", this.container);
      metadata.put("objectKey", name);
      metadata.put("file", this.getDelimiter() + name);
      metadata.put("filename", name.substring(name.lastIndexOf(this.getDelimiter()) + 1));
      metadata.put("mtime", properties.getLastModified() == null ? null : properties.getLastModified().toInstant().toEpochMilli());
      metadata.put("atime", properties.getLastAccessedTime() == null ? null : properties.getLastAccessedTime().toInstant().toEpochMilli());
      metadata.put("size", properties.getContentLength());
      metadata.put("continuationToken", continuationToken);
      return metadata;
   }

   // $FF: synthetic method
   BlobStorageAccessor(BlobStorageConnection x0, String x1, String x2, String x3, int x4, long x5, long x6, boolean x7, Object x8) {
      this(x0, x1, x2, x3, x4, x5, x6, x7);
   }

   public static class Builder {
      private BlobStorageConnection connection;
      private String container;
      private String commonPrefix;
      private String prefixPattern;
      private int maxResultsPerPage;
      private long timeout;
      private long fileProcessingDelay;
      private boolean ignoreEmptyBlobs;

      private Builder() {
      }

      public Builder setConnection(BlobStorageConnection connection) {
         this.connection = connection;
         return this;
      }

      public Builder setContainer(String container) {
         this.container = container;
         return this;
      }

      public Builder setCommonPrefix(String commonPrefix) {
         this.commonPrefix = commonPrefix;
         return this;
      }

      public Builder setPrefixPattern(String prefixPattern) {
         this.prefixPattern = prefixPattern;
         return this;
      }

      public Builder setMaxResultsPerPage(int maxResultsPerPage) {
         this.maxResultsPerPage = maxResultsPerPage;
         return this;
      }

      public Builder setTimeout(long timeout) {
         this.timeout = timeout;
         return this;
      }

      public Builder setFileProcessingDelay(long fileProcessingDelay) {
         this.fileProcessingDelay = fileProcessingDelay;
         return this;
      }

      public Builder setIgnoreEmptyBlobs(boolean ignoreEmptyBlobs) {
         this.ignoreEmptyBlobs = ignoreEmptyBlobs;
         return this;
      }

      public BlobStorageAccessor build() {
         Utils.checkNotNull(this.connection, "connection");
         Utils.checkNotNull(this.container, "container");
         return new BlobStorageAccessor(this.connection, this.container, this.commonPrefix, this.prefixPattern, this.maxResultsPerPage, this.timeout, this.fileProcessingDelay, this.ignoreEmptyBlobs);
      }

      // $FF: synthetic method
      Builder(Object x0) {
         this();
      }
   }
}

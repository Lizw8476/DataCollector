package com.streamsets.pipeline.stage.origin.client.datalake;

import com.azure.core.http.rest.PagedIterable;
import com.azure.core.http.rest.PagedResponse;
import com.azure.storage.file.datalake.DataLakeFileSystemClient;
import com.azure.storage.file.datalake.DataLakeServiceClient;
import com.azure.storage.file.datalake.models.DataLakeStorageException;
import com.azure.storage.file.datalake.models.FileRange;
import com.azure.storage.file.datalake.models.ListPathsOptions;
import com.azure.storage.file.datalake.models.PathItem;
import com.azure.storage.file.datalake.models.PathProperties;
import com.azure.storage.file.datalake.options.DataLakeFileInputStreamOptions;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.client.Errors;
import com.streamsets.pipeline.lib.dirspooler.client.ArchivingOption;
import com.streamsets.pipeline.lib.dirspooler.client.SpoolerClient;
import com.streamsets.pipeline.lib.dirspooler.client.SpoolerClientObject;
import com.streamsets.pipeline.lib.dirspooler.client.accessor.ClientAccessor;
import com.streamsets.pipeline.lib.dirspooler.client.offset.SpoolerOffset;
import com.streamsets.pipeline.stage.conf.connection.ADLSGen2Connection;
import com.streamsets.pipeline.stage.origin.client.Groups;
import java.io.InputStream;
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

public class DataLakeGen2Accessor implements ClientAccessor {
   private static final Logger LOG = LoggerFactory.getLogger(DataLakeGen2Accessor.class);
   private final ADLSGen2Connection connection;
   private final String container;
   private final String commonPrefix;
   private final String prefixPattern;
   private final int maxResultsPerPage;
   private final long timeout;
   private final long fileProcessingDelay;
   private DataLakeServiceClient client;

   public static Builder builder() {
      return new Builder();
   }

   private DataLakeGen2Accessor(ADLSGen2Connection connection, String container, String commonPrefix, String prefixPattern, int maxResultsPerPage, long timeout, long fileProcessingDelay) {
      this.connection = connection;
      this.container = container;
      this.commonPrefix = commonPrefix;
      this.prefixPattern = prefixPattern;
      this.maxResultsPerPage = maxResultsPerPage;
      this.timeout = timeout;
      this.fileProcessingDelay = fileProcessingDelay;
   }

   public void init(Stage.Context context, List issues) {
      try {
         this.client = this.connection.createADLSGen2ServiceClient();
      } catch (Exception var4) {
         LOG.error(Errors.ADLS_00.getMessage(), var4);
         issues.add(context.createConfigIssue(Groups.AZURE.name(), "conf.connection", Errors.ADLS_00, new Object[]{var4}));
      }

      if (issues.isEmpty()) {
         this.validateLocation(context, issues, this.container, Groups.AZURE.name(), "conf.connection.storageContainer");
      }

      if (issues.isEmpty()) {
         this.validatePath(context, issues, this.commonPrefix, Groups.FILE_CONFIG.name(), "conf.fileConfig.commonPrefix");
      }

   }

   public void validateLocation(Stage.Context context, List issues, String container, String configGroup, String configName) {
      try {
         if (!this.client.getFileSystemClient(container).exists()) {
            LOG.error(Errors.ADLS_01.getMessage(), container, "container not found");
            issues.add(context.createConfigIssue(configGroup, configName, Errors.ADLS_01, new Object[]{container, "container not found"}));
         }
      } catch (Exception var7) {
         LOG.error(Errors.ADLS_01.getMessage(), container, var7);
         issues.add(context.createConfigIssue(configGroup, configName, Errors.ADLS_01, new Object[]{container, var7}));
      }

   }

   public void validatePath(Stage.Context context, List issues, String path, String configGroup, String configName) {
      try {
         this.client.getFileSystemClient(this.container).getDirectoryClient(path).getProperties();
      } catch (Exception var7) {
         LOG.error(Errors.ADLS_05.getMessage(), path, var7);
         issues.add(context.createConfigIssue(configGroup, configName, Errors.ADLS_05, new Object[]{path, var7}));
      }

   }

   public String getClientName() {
      return "Data Lake Gen2";
   }

   public String getClientLocation() {
      return this.container;
   }

   public boolean objectExists(String objectKey) {
      return this.client.getFileSystemClient(this.container).getFileClient(objectKey).exists();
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
      Map metadata = new HashMap();
      PathProperties properties = this.client.getFileSystemClient(this.container).getFileClient(objectKey).getProperties();
      metadata.put("Content-Encoding", properties.getContentEncoding());
      metadata.put("Content-Language", properties.getContentLanguage());
      metadata.put("Content-MD5", properties.getContentMd5());
      metadata.put("Content-Disposition", properties.getContentDisposition());
      metadata.put("Cache-Control", properties.getCacheControl());
      if (properties.getMetadata() != null) {
         metadata.putAll(properties.getMetadata());
      }

      return metadata;
   }

   public Map generateCustomMetadata(String objectKey) {
      return new HashMap();
   }

   public Date getLastModified(String objectKey) {
      return new Date(this.client.getFileSystemClient(this.container).getFileClient(objectKey).getProperties().getLastModified().toInstant().toEpochMilli());
   }

   public String getETag(String objectKey) {
      return this.client.getFileSystemClient(this.container).getFileClient(objectKey).getProperties().getETag();
   }

   public long getSize(String objectKey) {
      return this.client.getFileSystemClient(this.container).getFileClient(objectKey).getProperties().getFileSize();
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

   private void lexicographicalSpool(SpoolerClient spoolerClient) {
      long currentTime = Instant.now().toEpochMilli();
      PagedIterable pagedIterable = this.client.getFileSystemClient(this.container).listPaths(this.getListOptions(), this.getTimeout());
      String currentToken = this.getInitialContinuationToken(spoolerClient, pagedIterable);
      Iterable response = pagedIterable.iterableByPage(currentToken);

      String nextToken;
      for(Iterator var7 = response.iterator(); var7.hasNext(); currentToken = nextToken) {
         PagedResponse filePage = (PagedResponse)var7.next();
         LOG.info("Retrieved item page with '{}' elements. Enqueuing...", filePage.getElements().stream().count());
         nextToken = null;

         for(Iterator var10 = filePage.getElements().iterator(); var10.hasNext(); nextToken = (String)filePage.getContinuationToken()) {
            PathItem item = (PathItem)var10.next();
            if (this.isItemAllowed(item, currentTime)) {
               spoolerClient.enqueueObject(this.create(item, currentToken));
            }
         }
      }

   }

   private void timestampSpool(SpoolerClient spoolerClient) {
      long currentTime = Instant.now().toEpochMilli();
      PagedIterable pagedIterable = this.client.getFileSystemClient(this.container).listPaths(this.getListOptions(), this.getTimeout());
      Iterable response = pagedIterable.iterableByPage(null);
      TreeSet timeSortedObjects = new TreeSet(Comparator.comparing(SpoolerClientObject::getLastModified).thenComparing(SpoolerClientObject::getKey));
      Iterator var7 = response.iterator();

      while(var7.hasNext()) {
         PagedResponse filePage = (PagedResponse)var7.next();
         LOG.info("Retrieved item page with '{}' elements. Generating timestamp-sorted list...", filePage.getElements().stream().count());
         Iterator var9 = filePage.getElements().iterator();

         while(var9.hasNext()) {
            PathItem item = (PathItem)var9.next();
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

   private boolean isItemAllowed(PathItem item, long currentTime) {
      long lastModified = item.getLastModified().toInstant().toEpochMilli();
      if (item.isDirectory()) {
         LOG.debug("Ignoring object '{}' as it's a directory", item.getName());
         return false;
      } else if (!this.hasProcessingDelayPassed(currentTime, lastModified)) {
         LOG.debug("Ignoring object '{}' with last modified timestamp {} ms as the processing delay of {} ms has not been reached - elapsed time is {} ms", new Object[]{item.getName(), lastModified, this.fileProcessingDelay, currentTime - lastModified});
         return false;
      } else {
         LOG.debug("Object '{}' with eTag '{}' and last modified timestamp {} ms is allowed", new Object[]{item.getName(), item.getETag(), lastModified});
         return true;
      }
   }

   private ListPathsOptions getListOptions() {
      return (new ListPathsOptions()).setPath(this.commonPrefix).setMaxResults(this.maxResultsPerPage).setRecursive(true);
   }

   private boolean hasProcessingDelayPassed(long currentTime, long lastModified) {
      return currentTime - lastModified >= this.fileProcessingDelay;
   }

   private Duration getTimeout() {
      return this.timeout < 0L ? null : Duration.ofMillis(this.timeout);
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
      } catch (DataLakeStorageException var6) {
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
         DataLakeFileInputStreamOptions options = new DataLakeFileInputStreamOptions();
         if (range > 0L) {
            FileRange fileRange = new FileRange(0L, range);
            options.setRange(fileRange);
         }

         return this.client.getFileSystemClient(this.container).getFileClient(objectKey).openInputStream(options).getInputStream();
      } catch (Exception var6) {
         LOG.error(Errors.ADLS_02.getMessage(), new Object[]{objectKey, this.container, var6});
         throw new StageException(Errors.ADLS_02, new Object[]{objectKey, this.container, var6});
      }
   }

   public void moveObject(String objectKey, String newContainer, String newPrefix) {
      LOG.debug("Move object with key '{}' from container '{}' to container '{}' with new prefix '{}'", new Object[]{objectKey, this.container, newContainer, newPrefix});

      try {
         String newObjectKey = newPrefix + (newPrefix.endsWith(this.getDelimiter()) ? "" : this.getDelimiter()) + objectKey.replace(this.getCommonPrefix(), "");
         newPrefix = newObjectKey.substring(0, newObjectKey.lastIndexOf(this.getDelimiter()));
         DataLakeFileSystemClient fsClient = this.client.getFileSystemClient(this.container);
         fsClient.getDirectoryClient(newPrefix).createIfNotExists();
         fsClient.getDirectoryClient(objectKey).rename(fsClient.getFileSystemName(), newObjectKey);
      } catch (Exception var6) {
         LOG.error(Errors.ADLS_11.getMessage(), new Object[]{objectKey, this.container, newContainer, newPrefix, var6});
         throw new StageException(Errors.ADLS_11, new Object[]{objectKey, this.container, newContainer, newPrefix, var6});
      }
   }

   public void deleteObject(String objectKey) {
      LOG.debug("Delete object with key '{}' from container '{}'", objectKey, this.container);

      try {
         this.client.getFileSystemClient(this.container).getFileClient(objectKey).delete();
      } catch (Exception var3) {
         LOG.error(Errors.ADLS_12.getMessage(), new Object[]{objectKey, this.container, var3});
         throw new StageException(Errors.ADLS_12, new Object[]{objectKey, this.container, var3});
      }
   }

   public void archiveObject(String objectKey, String newObjectContainer, String newObjectPrefix, ArchivingOption archivingOption) {
      if (StringUtils.isEmpty(newObjectContainer)) {
         newObjectContainer = this.container;
      }

      if (this.container.equals(newObjectContainer) && StringUtils.isEmpty(newObjectPrefix)) {
         LOG.warn("Post-processing '{}' operation for object was not performed. New location specified is the same as the current location. Data Lake container: {}; Object key: {}.", new Object[]{archivingOption.getLabel(), this.container, objectKey});
      } else {
         switch (archivingOption) {
            case MOVE_TO:
               this.moveObject(objectKey, newObjectContainer, newObjectPrefix);
               break;
            case COPY_TO:
               throw new StageException(Errors.ADLS_04, new Object[0]);
            default:
               throw new StageException(Errors.ADLS_07, new Object[]{archivingOption.getLabel()});
         }
      }

   }

   private SpoolerClientObject create(PathItem item, String continuationToken) {
      SpoolerClientObject object = new SpoolerClientObject(item.getName(), this.container, item.getContentLength(), new Date(item.getLastModified().toInstant().toEpochMilli()), item.getETag(), item.isDirectory());
      object.addMetadata(this.generateInitialMetadata(item));
      object.addCustomMetadata(this.generateInitialCustomMetadata(item, this.container, continuationToken));
      return object;
   }

   private Map generateInitialMetadata(PathItem item) {
      Map metadata = new HashMap();
      metadata.put("Creation-Time", item.getCreationTime());
      metadata.put("Last-Modified", item.getLastModified());
      metadata.put("Etag", item.getETag());
      metadata.put("Content-Length", item.getContentLength());
      return metadata;
   }

   private Map generateInitialCustomMetadata(PathItem item, String container, String continuationToken) {
      Map metadata = new HashMap();
      String name = item.getName();
      metadata.put("container", container);
      metadata.put("objectKey", name);
      metadata.put("file", this.getDelimiter() + name);
      metadata.put("filename", name.substring(name.lastIndexOf(this.getDelimiter()) + 1));
      metadata.put("mtime", item.getLastModified() == null ? null : item.getLastModified().toInstant().toEpochMilli());
      metadata.put("size", item.getContentLength());
      metadata.put("owner", item.getOwner());
      metadata.put("permissions", item.getPermissions());
      metadata.put("continuationToken", continuationToken);
      return metadata;
   }

   // $FF: synthetic method
   DataLakeGen2Accessor(ADLSGen2Connection x0, String x1, String x2, String x3, int x4, long x5, long x6, Object x7) {
      this(x0, x1, x2, x3, x4, x5, x6);
   }

   public static class Builder {
      private ADLSGen2Connection connection;
      private String container;
      private String commonPrefix;
      private String prefixPattern;
      private int maxResultsPerPage;
      private long timeout;
      private long fileProcessingDelay;

      private Builder() {
      }

      public Builder setConnection(ADLSGen2Connection connection) {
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

      public DataLakeGen2Accessor build() {
         Utils.checkNotNull(this.connection, "connection");
         Utils.checkNotNull(this.container, "container");
         return new DataLakeGen2Accessor(this.connection, this.container, this.commonPrefix, this.prefixPattern, this.maxResultsPerPage, this.timeout, this.fileProcessingDelay);
      }

      // $FF: synthetic method
      Builder(Object x0) {
         this();
      }
   }
}

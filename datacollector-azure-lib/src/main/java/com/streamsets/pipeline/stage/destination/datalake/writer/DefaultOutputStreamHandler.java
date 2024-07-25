package com.streamsets.pipeline.stage.destination.datalake.writer;

import com.google.common.base.Strings;
import com.microsoft.azure.datalake.store.ADLStoreClient;
import com.microsoft.azure.datalake.store.IfExists;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.generator.StreamCloseEventHandler;
import java.io.IOException;
import java.io.OutputStream;
import java.util.Date;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class DefaultOutputStreamHandler implements OutputStreamHelper {
   private static final Logger LOG = LoggerFactory.getLogger(DefaultOutputStreamHandler.class);
   private static final String DOT = ".";
   private final ADLStoreClient client;
   private final String uniquePrefix;
   private final String fileNameSuffix;
   private final long maxRecordsPerFile;
   private final long maxFileSize;
   private final String tempFileName;
   private final ConcurrentLinkedQueue closedPaths;

   DefaultOutputStreamHandler(ADLStoreClient client, String uniquePrefix, String fileNameSuffix, String uniqueId, long maxRecordsPerFile, long maxFileSize, ConcurrentLinkedQueue closedPaths) {
      this.client = client;
      this.uniquePrefix = uniquePrefix;
      this.fileNameSuffix = fileNameSuffix;
      this.maxRecordsPerFile = maxRecordsPerFile;
      this.maxFileSize = maxFileSize;
      this.tempFileName = "_tmp_" + uniquePrefix + "-" + uniqueId.replaceAll(":", "-") + this.getExtension();
      this.closedPaths = closedPaths;
   }

   public OutputStream getOutputStream(String filePath) throws IOException {
      return this.client.createFile(filePath, IfExists.FAIL);
   }

   public void commitFile(String tmpFilePath) throws IOException {
      String dirPath = this.getDirPathForFile(tmpFilePath);
      String filePath = dirPath + "/" + this.uniquePrefix + "-" + UUID.randomUUID() + this.getExtension();
      String tmpFileToRename = dirPath + "/" + this.tempFileName;
      LOG.debug("Renaming {} to {}", tmpFileToRename, filePath);
      boolean renamed = this.client.rename(tmpFileToRename, filePath);
      if (!renamed) {
         String errorMessage = Utils.format("Failed to rename file '{}' to '{}'", new Object[]{tmpFileToRename, filePath});
         LOG.error(errorMessage);
         throw new IOException(tmpFileToRename);
      } else {
         this.closedPaths.add(filePath);
      }
   }

   public String getTempFilePath(String dirPath, Record record, Date recordTime) throws ELEvalException {
      return dirPath + "/" + this.tempFileName;
   }

   public boolean shouldRoll(DataLakeDataGenerator dataGenerator) {
      if (this.maxRecordsPerFile <= 0L && this.maxFileSize <= 0L) {
         return false;
      } else {
         String tmpFilePath = dataGenerator.getFilePath() + '/' + this.tempFileName;
         if (this.maxRecordsPerFile > 0L && dataGenerator.getRecordCount() >= this.maxRecordsPerFile) {
            LOG.debug("Max Records per file reached, Num of records {} in the file path {}", dataGenerator.getRecordCount(), tmpFilePath);
            return true;
         } else if (this.maxFileSize > 0L && dataGenerator.getByteCount() >= this.maxFileSize) {
            LOG.debug("Max File Size reached, Size {} of the file path {}", dataGenerator.getByteCount(), tmpFilePath);
            return true;
         } else {
            return false;
         }
      }
   }

   public StreamCloseEventHandler getStreamCloseEventHandler() {
      return null;
   }

   private String getExtension() {
      StringBuilder extension = new StringBuilder();
      if (!Strings.isNullOrEmpty(this.fileNameSuffix)) {
         extension.append(".").append(this.fileNameSuffix);
      }

      return extension.toString();
   }
}

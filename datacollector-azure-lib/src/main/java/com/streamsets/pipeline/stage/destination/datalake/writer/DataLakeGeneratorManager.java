package com.streamsets.pipeline.stage.destination.datalake.writer;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.collect.ImmutableSet;
import com.microsoft.azure.datalake.store.ADLStoreClient;
import com.microsoft.azure.datalake.store.ContentSummary;
import com.microsoft.azure.datalake.store.oauth2.AzureADAuthenticator;
import com.microsoft.azure.datalake.store.oauth2.AzureADToken;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.config.WholeFileExistsAction;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.stage.destination.lib.DataGeneratorFormatConfig;
import java.io.IOException;
import java.util.Calendar;
import java.util.Date;
import java.util.Iterator;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DataLakeGeneratorManager {
   private static final Logger LOG = LoggerFactory.getLogger(DataLakeGeneratorManager.class);
   private final ADLStoreClient client;
   private final DataFormat dataFormat;
   private final DataGeneratorFormatConfig dataFormatConfig;
   private final String uniquePrefix;
   private final String fileNameSuffix;
   private final String fileNameEL;
   private final boolean dirPathTemplateInHeader;
   private final Target.Context context;
   private final ELEval dirPathTemplateEval;
   private final ELVars dirPathTemplateVars;
   private final ELEval fileNameEval;
   private final ELVars fileNameVars;
   private final boolean rollIfHeader;
   private final String rollHeaderName;
   private final long maxRecordsPerFile;
   private final long maxFileSize;
   private final WholeFileExistsAction wholeFileExistsAction;
   private final OutputStreamHelper outputStreamHelper;
   private final String authTokenEndpoint;
   private final String clientId;
   private final String clientKey;
   private final long idleTimeSecs;
   private final ConcurrentLinkedQueue closedPaths;
   private Map tmpFilePathToGenerators;

   public DataLakeGeneratorManager(ADLStoreClient client, DataFormat dataFormat, DataGeneratorFormatConfig dataFormatConfig, String uniquePrefix, String fileNameSuffix, String fileNameEL, boolean dirPathTemplateInHeader, Target.Context context, boolean rollIfHeader, String rollHeaderName, long maxRecordsPerFile, long maxFileSize, WholeFileExistsAction wholeFileExistsAction, String authTokenEndpoint, String clientId, String clientKey, long idleTimeSecs) {
      this.client = client;
      this.dataFormat = dataFormat;
      this.dataFormatConfig = dataFormatConfig;
      this.uniquePrefix = uniquePrefix;
      this.fileNameSuffix = fileNameSuffix;
      this.fileNameEL = fileNameEL;
      this.dirPathTemplateInHeader = dirPathTemplateInHeader;
      this.context = context;
      this.rollIfHeader = rollIfHeader;
      this.rollHeaderName = rollHeaderName;
      this.maxRecordsPerFile = maxRecordsPerFile;
      this.maxFileSize = maxFileSize;
      this.wholeFileExistsAction = wholeFileExistsAction;
      this.authTokenEndpoint = authTokenEndpoint;
      this.clientId = clientId;
      this.clientKey = clientKey;
      this.idleTimeSecs = idleTimeSecs;
      this.tmpFilePathToGenerators = new ConcurrentHashMap();
      this.closedPaths = new ConcurrentLinkedQueue();
      this.outputStreamHelper = this.getOutputStreamHelper();
      this.dirPathTemplateEval = context.createELEval("dirPathTemplate");
      this.dirPathTemplateVars = context.createELVars();
      this.fileNameEval = context.createELEval("fileNameEL");
      this.fileNameVars = context.createELVars();
   }

   void updateToken() throws IOException {
      AzureADToken token = AzureADAuthenticator.getTokenUsingClientCreds(this.authTokenEndpoint, this.clientId, this.clientKey);
      this.client.updateToken(token);
   }

   public String getFilePath(String dirPathTemplate, Record record, Date recordTime) throws StageException {
      String dirPath;
      if (this.dirPathTemplateInHeader) {
         dirPath = record.getHeader().getAttribute("targetDirectory");
         Utils.checkArgument(dirPath != null && !dirPath.isEmpty(), "Directory Path cannot be null");
      } else {
         dirPath = this.resolvePath(this.dirPathTemplateEval, this.dirPathTemplateVars, dirPathTemplate, recordTime, record);
      }

      dirPath = dirPath.replaceAll("/+", "/");
      if (dirPath.endsWith("/")) {
         dirPath = dirPath.substring(0, dirPath.length() - 1);
      }

      return this.outputStreamHelper.getTempFilePath(dirPath, record, recordTime);
   }

   public void closeAll() throws IOException, StageException {
      Set filePathsToClose = ImmutableSet.copyOf(this.tmpFilePathToGenerators.keySet());
      Iterator var2 = filePathsToClose.iterator();

      while(var2.hasNext()) {
         String filePath = (String)var2.next();
         this.close(filePath);
      }

   }

   void write(String filePath, Record record) throws StageException, IOException {
      DataLakeDataGenerator generator = this.getGenerator(filePath);
      generator.write(record);
   }

   void close(String filePath) throws IOException, StageException {
      DataLakeDataGenerator generator = (DataLakeDataGenerator)this.tmpFilePathToGenerators.remove(filePath);
      if (generator != null) {
         generator.close();
      }

      this.outputStreamHelper.commitFile(filePath);
   }

   void flush(String filePath) throws IOException {
      DataLakeDataGenerator generator = (DataLakeDataGenerator)this.tmpFilePathToGenerators.get(filePath);
      if (generator != null) {
         generator.flush();
      }

   }

   private DataLakeDataGenerator getGenerator(String dirPath) throws StageException, IOException {
      DataLakeDataGenerator generator = (DataLakeDataGenerator)this.tmpFilePathToGenerators.get(dirPath);
      if (generator == null) {
         generator = new DataLakeDataGenerator(dirPath, this.outputStreamHelper, this.dataFormatConfig, this.idleTimeSecs);
         this.tmpFilePathToGenerators.put(dirPath, generator);
      }

      return generator;
   }

   private OutputStreamHelper getOutputStreamHelper() {
      String uniqueId = this.context.getSdcId() + "-" + this.context.getPipelineId() + "-" + this.context.getRunnerId();
      return (OutputStreamHelper)(this.dataFormat != DataFormat.WHOLE_FILE ? new DefaultOutputStreamHandler(this.client, this.uniquePrefix, this.fileNameSuffix, uniqueId, this.maxRecordsPerFile, this.maxFileSize, this.closedPaths) : new WholeFileFormatOutputStreamHandler(this.context, this.client, this.uniquePrefix, this.fileNameEL, this.fileNameEval, this.fileNameVars, this.wholeFileExistsAction));
   }

   private String resolvePath(ELEval dirPathTemplateEval, ELVars dirPathTemplateVars, String dirPathTemplate, Date date, Record record) throws ELEvalException {
      RecordEL.setRecordInContext(dirPathTemplateVars, record);
      Optional.ofNullable(date).ifPresent((d) -> {
         Calendar calendar = Calendar.getInstance();
         calendar.setTime(d);
         TimeEL.setCalendarInContext(dirPathTemplateVars, calendar);
      });
      return (String)dirPathTemplateEval.eval(dirPathTemplateVars, dirPathTemplate, String.class);
   }

   @VisibleForTesting
   boolean shouldRoll(Record record, String tmpFilePath) {
      if (this.rollIfHeader && record.getHeader().getAttribute(this.rollHeaderName) != null) {
         return true;
      } else {
         Optional var10000 = Optional.ofNullable((DataLakeDataGenerator)this.tmpFilePathToGenerators.get(tmpFilePath));
         OutputStreamHelper var10001 = this.outputStreamHelper;
         Objects.requireNonNull(var10001);
         return (Boolean)var10000.map(var10001::shouldRoll).orElse(false);
      }
   }

   public void issueCachedEvents() throws IOException {
      String closedPath;
      while((closedPath = (String)this.closedPaths.poll()) != null) {
         this.produceCloseFileEvent(closedPath);
      }

   }

   private void produceCloseFileEvent(String finalPath) throws IOException {
      ContentSummary summary = this.client.getContentSummary(finalPath);
      DataLakeEvents.CLOSED_FILE.create(this.context).with("filepath", finalPath).with("filename", finalPath.substring(finalPath.lastIndexOf("/") + 1)).with("length", summary.length).createAndSend();
   }
}

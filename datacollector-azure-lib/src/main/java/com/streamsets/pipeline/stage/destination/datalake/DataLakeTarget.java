package com.streamsets.pipeline.stage.destination.datalake;

import com.microsoft.azure.datalake.store.ADLException;
import com.microsoft.azure.datalake.store.ADLStoreClient;
import com.microsoft.azure.datalake.store.ADLStoreOptions;
import com.microsoft.azure.datalake.store.IfExists;
import com.microsoft.azure.datalake.store.oauth2.AzureADAuthenticator;
import com.microsoft.azure.datalake.store.oauth2.AzureADToken;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.BaseTarget;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.lib.AzureUtils;
import com.streamsets.pipeline.lib.el.ELUtils;
import com.streamsets.pipeline.lib.el.FakeRecordEL;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;
import com.streamsets.pipeline.lib.executor.SafeScheduledExecutorService;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.destination.datalake.writer.DataLakeGeneratorManager;
import com.streamsets.pipeline.stage.destination.datalake.writer.DataLakeWriterThread;
import java.io.IOException;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.TimeZone;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** @deprecated */
@Deprecated
public class DataLakeTarget extends BaseTarget {
   private static final Logger LOG = LoggerFactory.getLogger(DataLakeTarget.class);
   private static final int MEGA_BYTE = 1048576;
   private final DataLakeConfigBean conf;
   private final int threadPoolSize = 1;
   private static final String EL_PREFIX = "${";
   private ADLStoreClient client;
   private ELEval dirPathTemplateEval;
   private ELVars dirPathTemplateVars;
   private ELEval timeDriverEval;
   private ELVars timeDriverVars;
   private Calendar calendar;
   private DataLakeGeneratorManager generatorManager;
   private ErrorRecordHandler errorRecordHandler;
   private SafeScheduledExecutorService scheduledExecutor;
   private long idleTimeSecs = -1L;
   public static final String TARGET_DIRECTORY_HEADER = "targetDirectory";

   public DataLakeTarget(DataLakeConfigBean conf) {
      this.conf = conf;
   }

   protected List init() {
      List issues = super.init();
      this.conf.init(this.getContext(), issues);
      this.errorRecordHandler = new DefaultErrorRecordHandler((Target.Context)this.getContext());
      this.scheduledExecutor = new SafeScheduledExecutorService(1, "data-lake-target");
      this.dirPathTemplateEval = ((Target.Context)this.getContext()).createELEval("dirPathTemplate");
      this.dirPathTemplateVars = ((Target.Context)this.getContext()).createELVars();
      this.timeDriverEval = ((Target.Context)this.getContext()).createELEval("timeDriver");
      this.timeDriverVars = ((Target.Context)this.getContext()).createELVars();
      this.calendar = Calendar.getInstance(TimeZone.getTimeZone(ZoneId.of(this.conf.timeZoneID)));
      if (this.conf.idleTimeout != null && !this.conf.idleTimeout.isEmpty()) {
         this.idleTimeSecs = this.initTimeConfigs(this.getContext(), "idleTimeout", this.conf.idleTimeout, Groups.OUTPUT, true, Errors.ADLS_06, issues);
      }

      if (this.conf.dirPathTemplate.startsWith("${")) {
         TimeEL.setCalendarInContext(this.dirPathTemplateVars, this.calendar);
         TimeNowEL.setTimeNowInContext(this.dirPathTemplateVars, new Date());
         ELUtils.validateExpression(this.conf.dirPathTemplate, this.getContext(), Groups.DATALAKE.getLabel(), "dataLakeConfig.dirPathTemplate", Errors.ADLS_00, issues);
      }

      if (this.conf.timeDriver.startsWith("${")) {
         TimeEL.setCalendarInContext(this.timeDriverVars, this.calendar);
         TimeNowEL.setTimeNowInContext(this.timeDriverVars, new Date());
         ELUtils.validateExpression(this.conf.timeDriver, this.getContext(), Groups.DATALAKE.getLabel(), "dataLakeConfig.timeDriver", Errors.ADLS_01, issues);
      }

      if (this.conf.dataFormat != DataFormat.WHOLE_FILE) {
         if (!this.conf.fileNameSuffix.isEmpty() && (this.conf.fileNameSuffix.startsWith(".") || this.conf.fileNameSuffix.contains("/"))) {
            issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.DATALAKE.name(), "dataLakeConfig.fileNameSuffix", Errors.ADLS_08, new Object[0]));
         }

         if (this.conf.maxRecordsPerFile < 0L) {
            issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.DATALAKE.name(), "dataLakeConfig.maxRecordsPerFile", Errors.ADLS_09, new Object[0]));
         }
      }

      String authEndPoint = this.resolveCredentialValue(this.conf.authTokenEndpoint, "dataLakeConfig.authTokenEndpoint", issues);
      String clientId = this.resolveCredentialValue(this.conf.clientId, "dataLakeConfig.clientId", issues);
      String clientKey = this.resolveCredentialValue(this.conf.clientKey, "dataLakeConfig.clientKey", issues);
      String accountFQDN = this.resolveCredentialValue(this.conf.accountFQDN, "dataLakeConfig.accountFQDN", issues);
      if (issues.isEmpty()) {
         try {
            this.client = this.createClient(authEndPoint, clientId, clientKey, accountFQDN);
            ADLStoreOptions adlStoreOptions = new ADLStoreOptions();
            adlStoreOptions.setUserAgentSuffix(AzureUtils.buildUserAgentString(this.getContext()));
            this.client.setOptions(adlStoreOptions);
            if (this.conf.checkPermission && !this.conf.dirPathTemplateInHeader) {
               this.validatePermission();
            }
         } catch (ELEvalException var8) {
            issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.DATALAKE.name(), "dataLakeConfig.dirPathTemplate", Errors.ADLS_00, new Object[]{var8.toString()}));
         } catch (IOException var9) {
            String errorMessage = var9.toString();
            if (var9 instanceof ADLException) {
               errorMessage = var9.getMessage();
               if (errorMessage == null) {
                  errorMessage = ((ADLException)var9).remoteExceptionMessage;
               }
            }

            LOG.error(Errors.ADLS_02.getMessage(), errorMessage, var9);
            issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.DATALAKE.name(), "dataLakeConfig.", Errors.ADLS_02, new Object[]{errorMessage}));
         }
      }

      if (issues.isEmpty()) {
         this.generatorManager = new DataLakeGeneratorManager(this.client, this.conf.dataFormat, this.conf.dataFormatConfig, this.conf.uniquePrefix, this.conf.fileNameSuffix, this.conf.dataFormatConfig.fileNameEL, this.conf.dirPathTemplateInHeader, (Target.Context)this.getContext(), this.conf.rollIfHeader, this.conf.rollHeaderName, this.conf.maxRecordsPerFile, this.conf.maxFileSize * 1048576L, this.conf.dataFormatConfig.wholeFileExistsAction, authEndPoint, clientId, clientKey, this.idleTimeSecs);
      }

      return issues;
   }

   private String resolveCredentialValue(CredentialValue credentialValue, String configName, List issues) {
      try {
         return credentialValue.get();
      } catch (StageException var5) {
         LOG.error(Errors.ADLS_15.getMessage(), var5.toString(), var5);
         issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.DATALAKE.name(), configName, Errors.ADLS_15, new Object[]{var5.toString()}));
         return null;
      }
   }

   ADLStoreClient createClient(String authTokenEndpoint, String clientId, String clientKey, String accountFQDN) throws IOException {
      AzureADToken token = AzureADAuthenticator.getTokenUsingClientCreds(authTokenEndpoint, clientId, clientKey);
      return ADLStoreClient.createClient(accountFQDN, token);
   }

   public void destroy() {
      if (this.generatorManager != null) {
         try {
            this.generatorManager.closeAll();
            this.generatorManager.issueCachedEvents();
         } catch (IOException | StageException var3) {
            String errorMessage = var3.toString();
            if (var3 instanceof ADLException) {
               errorMessage = var3.getMessage();
               if (errorMessage == null) {
                  errorMessage = ((ADLException)var3).remoteExceptionMessage;
               }
            }

            LOG.error(Errors.ADLS_04.getMessage(), errorMessage, var3);
         }
      }

      if (this.scheduledExecutor != null && !this.scheduledExecutor.isTerminated()) {
         this.scheduledExecutor.shutdown();
         this.scheduledExecutor = null;
      }

      super.destroy();
   }

   public void write(Batch batch) throws StageException {
      List futures = new ArrayList();
      List errorRecords = new ArrayList();
      Map recordsPerFile = this.getRecordsPerFile(batch);
      Iterator var5 = recordsPerFile.entrySet().iterator();

      while(var5.hasNext()) {
         Map.Entry entry = (Map.Entry)var5.next();
         String filePath = (String)entry.getKey();
         List records = (List)entry.getValue();
         Callable worker = new DataLakeWriterThread(this.generatorManager, filePath, records);
         Future future = this.scheduledExecutor.submit(worker);
         futures.add(future);
      }

      var5 = futures.iterator();

      while(var5.hasNext()) {
         Future f = (Future)var5.next();

         try {
            List result = (List)f.get();
            errorRecords.addAll(result);
         } catch (InterruptedException var12) {
            LOG.error("Interrupted data generation thread", var12);
            Thread.currentThread().interrupt();
         } catch (ExecutionException var13) {
            if (var13.getCause() instanceof StageException) {
               throw (StageException)var13.getCause();
            }

            throw new StageException(Errors.ADLS_11, new Object[]{var13.toString(), var13});
         }
      }

      var5 = errorRecords.iterator();

      while(var5.hasNext()) {
         OnRecordErrorException errorRecord = (OnRecordErrorException)var5.next();
         LOG.error(errorRecord.getErrorCode().getMessage(), errorRecord.toString());
         this.errorRecordHandler.onError(errorRecord);
      }

      try {
         this.generatorManager.issueCachedEvents();
      } catch (IOException var11) {
         throw new StageException(Errors.ADLS_12, new Object[]{String.valueOf(var11), var11});
      }
   }

   private Map getRecordsPerFile(Batch batch) throws StageException {
      Iterator recordIterator = batch.getRecords();
      Map recordsPerFile = new HashMap();

      while(recordIterator.hasNext()) {
         Record record = (Record)recordIterator.next();

         try {
            Date recordTime = ELUtils.getRecordTime(this.timeDriverEval, this.timeDriverVars, this.conf.timeDriver, record);
            if (recordTime == null) {
               LOG.error(Errors.ADLS_07.getMessage(), this.conf.timeDriver);
               this.errorRecordHandler.onError(new OnRecordErrorException(record, Errors.ADLS_07, new Object[]{this.conf.timeDriver}));
            }

            String filePath = this.generatorManager.getFilePath(this.conf.dirPathTemplate, record, recordTime);
            List records = (List)recordsPerFile.get(filePath);
            if (records == null) {
               records = new ArrayList();
            }

            ((List)records).add(record);
            recordsPerFile.put(filePath, records);
         } catch (ELEvalException var8) {
            LOG.error(Errors.ADLS_00.getMessage(), var8.toString(), var8);
            this.errorRecordHandler.onError(new OnRecordErrorException(record, Errors.ADLS_00, new Object[]{var8.toString(), var8}));
         }
      }

      return recordsPerFile;
   }

   private void validatePermission() throws ELEvalException, IOException {
      ELVars vars = ((Target.Context)this.getContext()).createELVars();
      ELEval elEval = ((Target.Context)this.getContext()).createELEval("dirPathTemplate", new Class[]{FakeRecordEL.class});
      TimeEL.setCalendarInContext(vars, this.calendar);
      String dirPath = (String)elEval.eval(vars, this.conf.dirPathTemplate, String.class);
      String filePath = dirPath + "/" + UUID.randomUUID();
      String octalPermission = "0770";
      if (!this.client.checkExists(filePath)) {
         this.client.createFile(filePath, null, "0770", true);
         this.client.delete(filePath);
      }

   }

   private long initTimeConfigs(Stage.Context context, String configName, String configuredValue, Groups configGroup, boolean allowNegOne, Errors errorCode, List issues) {
      long timeInSecs = 0L;

      try {
         ELEval timeEvaluator = context.createELEval(configName);
         context.parseEL(configuredValue);
         timeInSecs = (Long)timeEvaluator.eval(context.createELVars(), configuredValue, Long.class);
         if (timeInSecs <= 0L && (!allowNegOne || timeInSecs != -1L)) {
            issues.add(context.createConfigIssue(configGroup.name(), "dataLakeConfig." + configName, errorCode, new Object[0]));
         }
      } catch (Exception var11) {
         issues.add(context.createConfigIssue(configGroup.name(), "dataLakeConfig." + configName, Errors.ADLS_10, new Object[]{configuredValue, var11.toString(), var11}));
      }

      return timeInSecs;
   }
}

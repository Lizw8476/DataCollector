package com.streamsets.pipeline.stage.destination.waveanalytics;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.collect.ImmutableList;
import com.sforce.soap.partner.Connector;
import com.sforce.soap.partner.Error;
import com.sforce.soap.partner.PartnerConnection;
import com.sforce.soap.partner.QueryResult;
import com.sforce.soap.partner.SaveResult;
import com.sforce.soap.partner.sobject.SObject;
import com.sforce.ws.ConnectionException;
import com.sforce.ws.ConnectorConfig;
import com.sforce.ws.SessionRenewer;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.BaseTarget;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.config.CsvHeader;
import com.streamsets.pipeline.config.CsvMode;
import com.streamsets.pipeline.lib.generator.delimited.DelimitedCharDataGenerator;
import com.streamsets.pipeline.lib.salesforce.ForceUtils;
import com.streamsets.pipeline.lib.waveanalytics.Errors;
import com.streamsets.pipeline.lib.waveanalytics.WaveAnalyticsConfigBean;
import java.io.IOException;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeoutException;
import javax.xml.namespace.QName;
import org.apache.commons.lang.StringUtils;
import org.eclipse.jetty.client.HttpClient;
import org.eclipse.jetty.client.api.ContentResponse;
import org.eclipse.jetty.client.util.StringContentProvider;
import org.eclipse.jetty.http.HttpMethod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class WaveAnalyticsTarget extends BaseTarget {
   private static final Logger LOG = LoggerFactory.getLogger(WaveAnalyticsTarget.class);
   private static final String dataflowList = "/insights/internal_api/v1.0/esObject/workflow";
   private static final String dataflowJson = "/insights/internal_api/v1.0/esObject/workflow/%s/json";
   private static final String startDataflow = "/insights/internal_api/v1.0/esObject/workflow/%s/start";
   private static final String queryInterruptedUploadsPrefix = "SELECT Id FROM InsightsExternalData WHERE Action = 'None' AND EdgemartAlias LIKE '%s%%'";
   private static final String queryInterruptedUploadsExact = "SELECT Id FROM InsightsExternalData WHERE Action = 'None' AND EdgemartAlias = '%s'";
   private static final String CONF_PREFIX = "conf";
   private static final List DONE = ImmutableList.of("Completed", "CompletedWithWarnings", "Failed", "NotProcessed");
   private static final int MAX_DATA_PART_SIZE = 10485760;
   private final WaveAnalyticsConfigBean conf;
   private PartnerConnection connection;
   private String restEndpoint;
   private String datasetID = null;
   private int partNumber = 1;
   private long lastBatchTime = 0L;
   private String datasetName = null;
   private HttpClient httpClient;
   private boolean firstBatch = true;

   public WaveAnalyticsTarget(WaveAnalyticsConfigBean conf) {
      this.conf = conf;
   }

   private void openDataset() throws ConnectionException, StageException {
      this.datasetName = this.conf.edgemartAliasPrefix;
      if (this.conf.appendTimestamp) {
         this.datasetName = this.datasetName + "_" + System.currentTimeMillis();
      }

      SObject sobj = new SObject();
      sobj.setType("InsightsExternalData");
      sobj.setField("Format", "Csv");
      sobj.setField("EdgemartAlias", this.datasetName);
      sobj.setField("MetadataJson", this.conf.metadataJson.getBytes(StandardCharsets.UTF_8));
      sobj.setField("Operation", this.conf.operation.getLabel());
      sobj.setField("Action", "None");
      if (!StringUtils.isEmpty(this.conf.edgemartContainer)) {
         sobj.setField("EdgemartContainer", this.conf.edgemartContainer);
      }

      SaveResult[] results = this.connection.create(new SObject[]{sobj});
      SaveResult[] var3 = results;
      int var4 = results.length;

      for(int var5 = 0; var5 < var4; ++var5) {
         SaveResult sv = var3[var5];
         if (sv.isSuccess()) {
            this.datasetID = sv.getId();
            this.partNumber = 1;
            LOG.info("Success creating InsightsExternalData: " + this.datasetID);
         } else {
            Error[] var7 = sv.getErrors();
            int var8 = var7.length;
            byte var9 = 0;
            if (var9 < var8) {
               Error e = var7[var9];
               throw new StageException(Errors.WAVE_01, new Object[]{e.getMessage()});
            }
         }
      }

   }

   private void writeToDataset(Batch batch) throws StageException {
      Iterator batchIterator = batch.getRecords();
      int lastBufferLength = 0;
      String overflow = new String();

      while(batchIterator.hasNext() || overflow.length() > 0) {
         StringWriter writer = new StringWriter();
         writer.write(overflow);
         new String();
         CsvHeader csvHeader = this.conf.metadataJson.isEmpty() && this.partNumber == 1 ? CsvHeader.WITH_HEADER : CsvHeader.NO_HEADER;

         DelimitedCharDataGenerator gen;
         try {
            gen = new DelimitedCharDataGenerator(writer, CsvMode.CSV.getFormat(), csvHeader, "header", "value", null);
         } catch (IOException var20) {
            throw new StageException(Errors.WAVE_01, new Object[]{var20});
         }

         while(batchIterator.hasNext()) {
            Record record = (Record)batchIterator.next();

            try {
               gen.write(record);
               gen.flush();
            } catch (Exception var21) {
               switch (((Target.Context)this.getContext()).getOnErrorRecord()) {
                  case DISCARD:
                     break;
                  case TO_ERROR:
                     ((Target.Context)this.getContext()).toError(record, Errors.WAVE_01, new Object[]{var21.toString()});
                     break;
                  case STOP_PIPELINE:
                     throw new StageException(Errors.WAVE_01, new Object[]{var21.toString()});
                  default:
                     throw new IllegalStateException(Utils.format("Unknown OnError value '{}'", new Object[]{((Target.Context)this.getContext()).getOnErrorRecord(), var21}));
               }
            }

            int bufferLength = writer.getBuffer().length();
            if (bufferLength > 10485760) {
               break;
            }

            lastBufferLength = bufferLength;
         }

         try {
            gen.close();
         } catch (IOException var19) {
            throw new StageException(Errors.WAVE_01, new Object[]{var19});
         }

         String data = writer.getBuffer().substring(0, lastBufferLength);
         overflow = writer.getBuffer().substring(lastBufferLength);
         lastBufferLength = 0;
         SObject sobj = new SObject();
         sobj.setType("InsightsExternalDataPart");
         sobj.setField("DataFile", data.getBytes(StandardCharsets.UTF_8));
         sobj.setField("InsightsExternalDataId", this.datasetID);
         sobj.setField("PartNumber", this.partNumber);
         ++this.partNumber;

         try {
            SaveResult[] results = this.connection.create(new SObject[]{sobj});
            SaveResult[] var11 = results;
            int var12 = results.length;

            for(int var13 = 0; var13 < var12; ++var13) {
               SaveResult sv = var11[var13];
               if (sv.isSuccess()) {
                  String rowId = sv.getId();
                  LOG.info("Success creating InsightsExternalDataPart: " + rowId);
               } else {
                  Error[] var25 = sv.getErrors();
                  int var16 = var25.length;
                  byte var17 = 0;
                  if (var17 < var16) {
                     Error e = var25[var17];
                     throw new StageException(Errors.WAVE_01, new Object[]{e.getMessage()});
                  }
               }
            }
         } catch (ConnectionException var22) {
            throw new StageException(Errors.WAVE_01, new Object[]{ForceUtils.getExceptionCode(var22), var22});
         }
      }

   }

   private String getDataflowId() throws StageException {
      LOG.info("getDataflowId: " + this.restEndpoint + "/insights/internal_api/v1.0/esObject/workflow");

      try {
         String json = this.httpClient.newRequest(this.restEndpoint + "/insights/internal_api/v1.0/esObject/workflow").header("Authorization", "OAuth " + this.connection.getConfig().getSessionId()).send().getContentAsString();
         LOG.info("Got dataflow list: {}", json);
         ObjectMapper mapper = new ObjectMapper();
         DataflowList dataflows = (DataflowList)mapper.readValue(json, DataflowList.class);

         for(int i = 0; i < dataflows.result.size(); ++i) {
            Result r = (Result)dataflows.result.get(i);
            if (r.name.equals(this.conf.dataflowName)) {
               return r._uid;
            }
         }

         return null;
      } catch (TimeoutException | ExecutionException | IOException | InterruptedException var6) {
         throw new StageException(Errors.WAVE_02, new Object[]{var6.getMessage(), var6});
      }
   }

   private String getDataflowJson(String dataflowId) throws StageException {
      try {
         return this.httpClient.newRequest(String.format(this.restEndpoint + "/insights/internal_api/v1.0/esObject/workflow/%s/json", dataflowId)).header("Authorization", "OAuth " + this.connection.getConfig().getSessionId()).send().getContentAsString();
      } catch (TimeoutException | ExecutionException | InterruptedException var3) {
         throw new StageException(Errors.WAVE_03, new Object[]{var3.getMessage(), var3});
      }
   }

   private void putDataflowJson(String dataflowId, String payload) throws StageException {
      try {
         ContentResponse response = this.httpClient.newRequest(String.format(this.restEndpoint + "/insights/internal_api/v1.0/esObject/workflow/%s/json", dataflowId)).method("PATCH").content(new StringContentProvider(payload), "application/json").header("Authorization", "OAuth " + this.connection.getConfig().getSessionId()).send();
         int statusCode = response.getStatus();
         String content = response.getContentAsString();
         LOG.info("PATCH dataflow with result {} content {}", statusCode, content);
      } catch (TimeoutException | ExecutionException | InterruptedException var6) {
         LOG.error("PATCH dataflow with result {}", var6.getMessage());
         throw new StageException(Errors.WAVE_03, new Object[]{var6.getMessage(), var6});
      }
   }

   private void runDataflow(String dataflowId) throws StageException {
      try {
         ContentResponse response = this.httpClient.newRequest(this.restEndpoint + String.format("/insights/internal_api/v1.0/esObject/workflow/%s/start", dataflowId)).method(HttpMethod.PUT).header("Authorization", "OAuth " + this.connection.getConfig().getSessionId()).send();
         int statusCode = response.getStatus();
         String content = response.getContentAsString();
         LOG.info("PUT dataflow with result {} content {}", statusCode, content);
      } catch (TimeoutException | ExecutionException | InterruptedException var5) {
         LOG.error("PUT dataflow with result {}", var5.getMessage());
         throw new StageException(Errors.WAVE_03, new Object[]{var5.getMessage(), var5});
      }
   }

   private String addDatasetToDataflow(String dataflowJson) throws IOException {
      ObjectMapper mapper = new ObjectMapper();
      Map dataflow = (Map)mapper.readValue(dataflowJson, new TypeReference<Object>() {
      });
      List result = (List)dataflow.get("result");
      Map workflow = null;

      for(int i = 0; i < result.size(); ++i) {
         Map w = (Map)result.get(i);
         if (w.get("name").equals(this.conf.dataflowName)) {
            workflow = w;
            break;
         }
      }

      if (workflow == null) {
         LOG.info("Can't find dataflow " + this.conf.dataflowName);
         return null;
      } else {
         Map workflowDefinition = (Map)workflow.get("workflowDefinition");
         String extractSource = "Extract_" + this.datasetName;
         Map parameters = new HashMap();
         parameters.put("alias", this.datasetName);
         Map extractDataset = new HashMap();
         extractDataset.put("action", "edgemart");
         extractDataset.put("parameters", parameters);
         String appendJob = "Append_" + this.conf.edgemartAliasPrefix;
         Map append = (Map)((Map)workflowDefinition).get(appendJob);
         if (append == null) {
            LOG.info("Can't find {} in dataflow {}", appendJob, this.conf.dataflowName);
            String registerJob = "Register_" + this.conf.edgemartAliasPrefix;
            Map register = (Map)((Map)workflowDefinition).get(registerJob);
            if (register == null) {
               LOG.info("Can't find {} in dataflow {}", registerJob, this.conf.dataflowName);
               LOG.info("Clearing out dataflow");
               workflowDefinition = new HashMap();
               parameters = new HashMap();
               parameters.put("alias", this.conf.edgemartAliasPrefix);
               parameters.put("name", this.conf.edgemartAliasPrefix);
               parameters.put("source", extractSource);
               Map register = new HashMap();
               register.put("action", "sfdcRegister");
               register.put("parameters", parameters);
               ((Map)workflowDefinition).put(registerJob, register);
            } else {
               LOG.info("Creating append job in dataflow {}", this.conf.dataflowName);
               Map regParams = (Map)register.get("parameters");
               parameters = new HashMap();
               parameters.put("sources", Arrays.asList(regParams.get("source"), extractSource));
               Map append = new HashMap();
               append.put("action", "append");
               append.put("parameters", parameters);
               ((Map)workflowDefinition).put(appendJob, append);
               regParams.put("source", appendJob);
            }
         } else {
            Map parameters2 = (Map)append.get("parameters");
            List sources = (List)parameters2.get("sources");
            sources.add(extractSource);
         }

         ((Map)workflowDefinition).put(extractSource, extractDataset);
         Map map = new HashMap();
         map.put("workflowDefinition", workflowDefinition);
         return mapper.writeValueAsString(map);
      }
   }

   private void commitDataset(String id) throws StageException, ConnectionException, IOException {
      SObject sobj = new SObject();
      sobj.setType("InsightsExternalData");
      sobj.setField("Action", "Process");
      sobj.setId(id);
      SaveResult[] results = this.connection.update(new SObject[]{sobj});
      SaveResult[] var4 = results;
      int sleepTime = results.length;

      String newDataflowJson;
      int var9;
      for(int var6 = 0; var6 < sleepTime; ++var6) {
         SaveResult sv = var4[var6];
         if (sv.isSuccess()) {
            newDataflowJson = sv.getId();
            LOG.info("Success updating InsightsExternalData: {}", newDataflowJson);
         } else {
            Error[] var19 = sv.getErrors();
            var9 = var19.length;
            byte var10 = 0;
            if (var10 < var9) {
               Error e = var19[var10];
               throw new StageException(Errors.WAVE_01, new Object[]{e.getMessage()});
            }
         }
      }

      if (this.conf.useDataflow) {
         boolean done = false;
         sleepTime = 1000;

         while(true) {
            while(!done) {
               try {
                  Thread.sleep((long)sleepTime);
                  sleepTime *= 2;
               } catch (InterruptedException var13) {
                  Thread.currentThread().interrupt();
               }

               QueryResult queryResults = this.connection.query("SELECT Status, StatusMessage FROM InsightsExternalData WHERE Id = '" + this.datasetID + "'");
               if (queryResults.getSize() > 0) {
                  SObject[] var17 = queryResults.getRecords();
                  int var20 = var17.length;

                  for(var9 = 0; var9 < var20; ++var9) {
                     SObject s = var17[var9];
                     String status = (String)s.getField("Status");
                     LOG.info("Dataset status is {}", status);
                     if (DONE.contains(status)) {
                        done = true;
                        String statusMessage = (String)s.getField("StatusMessage");
                        if (statusMessage != null) {
                           LOG.info("Dataset status message is {}", statusMessage);
                        }
                     }
                  }
               } else {
                  LOG.warn("Can't find InsightsExternalData with Id " + this.datasetID);
               }
            }

            String dataflowId = this.getDataflowId();
            String dataflowJson = this.getDataflowJson(dataflowId);
            LOG.info("Got dataflow json: {}", dataflowJson);
            newDataflowJson = this.addDatasetToDataflow(dataflowJson);
            LOG.info("Uploading dataflow {}", newDataflowJson);
            this.putDataflowJson(dataflowId, newDataflowJson);
            if (this.conf.runDataflow) {
               LOG.info("Running dataflow {}", dataflowId);
               this.runDataflow(dataflowId);
            }
            break;
         }
      }

      this.datasetID = null;
   }

   private void processPartialUploads() {
      try {
         LOG.info("Looking for partial uploads for {}", this.conf.edgemartAliasPrefix);
         String query = this.conf.appendTimestamp ? "SELECT Id FROM InsightsExternalData WHERE Action = 'None' AND EdgemartAlias LIKE '%s%%'" : "SELECT Id FROM InsightsExternalData WHERE Action = 'None' AND EdgemartAlias = '%s'";
         QueryResult result = this.connection.query(String.format(query, this.conf.edgemartAliasPrefix));
         SObject[] var3 = result.getRecords();
         int var4 = var3.length;

         for(int var5 = 0; var5 < var4; ++var5) {
            SObject record = var3[var5];
            this.commitDataset(record.getId());
         }

      } catch (ConnectionException | StageException | IOException var7) {
         throw new StageException(Errors.WAVE_07, new Object[]{ForceUtils.getExceptionCode(var7), var7});
      }
   }

   protected List init() {
      List issues = super.init();
      Optional var10000 = Optional.ofNullable(this.conf.init(this.getContext(), "conf"));
      Objects.requireNonNull(issues);
      var10000.ifPresent(issues::addAll);
      String var5 = this.conf.connection.apiVersion;
      Objects.requireNonNull(this.conf.connection);
      if (!var5.matches("\\d+\\.?\\d+\\.?\\d+")) {
         issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.FORCE.name(), "forceConfig.apiVersion", com.streamsets.pipeline.lib.salesforce.Errors.FORCE_51, new Object[0]));
      }

      try {
         ConnectorConfig partnerConfig = ForceUtils.createPartnerConfig(this.conf, new WaveSessionRenewer());
         this.connection = Connector.newConnection(partnerConfig);
         LOG.info("Successfully authenticated as {}", this.conf.connection.username);
         if (this.conf.connection.mutualAuth.useMutualAuth) {
            ForceUtils.setupMutualAuth(partnerConfig, this.conf.connection.mutualAuth);
         }

         String soapEndpoint = this.connection.getConfig().getServiceEndpoint();
         this.restEndpoint = soapEndpoint.substring(0, soapEndpoint.indexOf("services/Soap/"));
         this.httpClient = new HttpClient(ForceUtils.makeSslContextFactory(this.conf));
         if (this.conf.connection.useProxy) {
            ForceUtils.setProxy(this.httpClient, this.conf);
         }

         this.httpClient.start();
      } catch (Exception var4) {
         LOG.error("Exception during init()", var4);
         issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.FORCE.name(), "forceConfig.authEndpoint", Errors.WAVE_00, new Object[]{ForceUtils.getExceptionCode(var4) + ", " + ForceUtils.getExceptionMessage(var4)}));
      }

      return issues;
   }

   public void destroy() {
      LOG.info("In ForceTarget destroy(), datasetID is " + this.datasetID);
      if (this.datasetID != null) {
         try {
            this.commitDataset(this.datasetID);
         } catch (Exception var3) {
            LOG.error("Exception updating InsightsExternalData", var3);
         }
      }

      if (this.httpClient != null) {
         try {
            this.httpClient.stop();
         } catch (Exception var2) {
            LOG.error("Exception stopping HttpClient", var2);
         }
      }

      super.destroy();
   }

   public void write(Batch batch) throws StageException {
      if (this.firstBatch) {
         if (!this.conf.skipRecovery) {
            this.processPartialUploads();
         }

         this.firstBatch = false;
      }

      if (!batch.getRecords().hasNext()) {
         LOG.info("Empty batch");
         if (System.currentTimeMillis() > this.lastBatchTime + (long)this.conf.datasetWaitTime * 1000L && this.datasetID != null) {
            LOG.info("Committing dataset");

            try {
               this.commitDataset(this.datasetID);
            } catch (Exception var4) {
               throw new StageException(Errors.WAVE_01, new Object[]{var4});
            }
         }
      } else {
         LOG.info("Opening dataset");
         if (this.datasetID == null) {
            try {
               this.openDataset();
               if (this.datasetID == null) {
                  throw new StageException(Errors.WAVE_06, new Object[0]);
               }
            } catch (ConnectionException var3) {
               throw new StageException(Errors.WAVE_01, new Object[]{ForceUtils.getExceptionCode(var3), var3});
            }
         }

         LOG.info("Writing batch to dataset");
         this.writeToDataset(batch);
         this.lastBatchTime = System.currentTimeMillis();
      }

   }

   private class WaveSessionRenewer implements SessionRenewer {
      private WaveSessionRenewer() {
      }

      public SessionRenewer.SessionRenewalHeader renewSession(ConnectorConfig config) throws ConnectionException {
         try {
            WaveAnalyticsTarget.this.connection = Connector.newConnection(ForceUtils.createPartnerConfig(WaveAnalyticsTarget.this.conf, WaveAnalyticsTarget.this.new WaveSessionRenewer()));
         } catch (StageException var3) {
            throw new ConnectionException("Can't create partner config", var3);
         }

         SessionRenewer.SessionRenewalHeader header = new SessionRenewer.SessionRenewalHeader();
         header.name = new QName("urn:enterprise.soap.sforce.com", "SessionHeader");
         header.headerElement = WaveAnalyticsTarget.this.connection.getSessionHeader();
         return header;
      }

      // $FF: synthetic method
      WaveSessionRenewer(Object x1) {
         this();
      }
   }
}

package com.streamsets.pipeline.stage.destination;

import com.aerospike.client.AerospikeClient;
import com.aerospike.client.AerospikeException;
import com.aerospike.client.BatchRecord;
import com.aerospike.client.BatchWrite;
import com.aerospike.client.Key;
import com.aerospike.client.ResultCode;
import com.aerospike.client.Value;
import com.aerospike.client.policy.BatchPolicy;
import com.google.common.collect.Lists;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.ConfigIssue;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.BaseTarget;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.config.AerospikeClientConfigBean;
import com.streamsets.pipeline.stage.config.AerospikeConfigErrors;
import com.streamsets.pipeline.stage.config.AerospikeRecordExistsAction;
import com.streamsets.pipeline.stage.connection.AerospikeClientConnectionUtils;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.Iterator;
import java.util.List;
import java.util.Spliterators;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AerospikeClientTarget extends BaseTarget {
   AerospikeClientConfigBean aerospikeClientConfigBean;
   AerospikeClient aerospikeClient;
   ELVars elVars;
   ELEval namespaceElEval;
   ELEval setElEval;
   ELEval keyElEval;
   ErrorRecordHandler errorRecordHandler;
   private static final String AEROSPIKE_ERROR_CODE_HEADER_KEY = "aerospike-error-result-code";
   private static final String AEROSPIKE_ERROR_DETAILS_HEADER_KEY = "aerospike-error-detail";
   private static final Logger LOG = LoggerFactory.getLogger(AerospikeClientTarget.class);

   public AerospikeClientTarget(AerospikeClientConfigBean aerospikeClientConfigBean) {
      this.aerospikeClientConfigBean = aerospikeClientConfigBean;
   }

   public void write(Batch batch) {
      this.writeBatch(batch);
   }

   private void writeBatch(Batch batch) {
      List aerospikeRecords = (List)StreamSupport.stream(Spliterators.spliteratorUnknownSize(batch.getRecords(), 16), false).map(this::toAerospikeBatchRecord).collect(Collectors.toList());
      AerospikeClientConnectionUtils.safeAerospikeClientCall(() -> {
         if (!this.aerospikeClient.operate(null, aerospikeRecords)) {
            LOG.warn("Not all batch operations succeed.");
            this.sendErrorRecordsToErrorStream(batch, aerospikeRecords);
         }

         return null;
      }, (aerospikeError) -> {
         this.errorRecordHandler.onError(Lists.newArrayList(batch.getRecords()), new StageException(aerospikeError.errorCode, new Object[]{aerospikeError.exceptionResultCode, aerospikeError.exception}));
      });
   }

   private void sendErrorRecordsToErrorStream(Batch batch, List aerospikeRecords) {
      int index = 0;
      List errorRecords = new ArrayList();
      Iterator it = batch.getRecords();

      while(it.hasNext()) {
         Record errorRecord = (Record)it.next();
         int resultCode = ((BatchRecord)aerospikeRecords.get(index++)).resultCode;
         if (resultCode != 0) {
            String errorDetail = ResultCode.getResultString(resultCode);
            LOG.warn("Record failed with {}", errorDetail);
            errorRecord.getHeader().setAttribute("aerospike-error-result-code", String.valueOf(resultCode));
            errorRecord.getHeader().setAttribute("aerospike-error-detail", errorDetail);
            errorRecords.add(errorRecord);
         }
      }

      int totalRecord = aerospikeRecords.size();
      int failedRecords = errorRecords.size();
      this.errorRecordHandler.onError(errorRecords, new StageException(AerospikeConfigErrors.AEROSPIKE_12, new Object[]{totalRecord, failedRecords}));
   }

   private BatchWrite toAerospikeBatchRecord(Record sdcRecord) {
      return AerospikeRecordUtils.toAerospikeBatchRecord(sdcRecord, this.getAerospikeRecordKey(sdcRecord), this.aerospikeClient.getBatchWritePolicyDefault(), this.aerospikeClientConfigBean.mergeMapBins, this.aerospikeClientConfigBean.appendListBins);
   }

   private Key getAerospikeRecordKey(Record sdcRecord) {
      RecordEL.setRecordInContext(this.elVars, sdcRecord);
      TimeEL.setCalendarInContext(this.elVars, Calendar.getInstance());
      TimeNowEL.setTimeNowInContext(this.elVars, new Date());
      String namespace = (String)this.namespaceElEval.eval(this.elVars, this.aerospikeClientConfigBean.namespace, String.class);
      String set = (String)this.setElEval.eval(this.elVars, this.aerospikeClientConfigBean.set, String.class);
      Object key = this.keyElEval.eval(this.elVars, this.aerospikeClientConfigBean.key, Object.class);
      return this.createKey(namespace, set, key);
   }

   private Key createKey(String namespace, String set, Object key) {
      try {
         Key aerospikeKey;
         if (key.getClass().equals(String.class)) {
            aerospikeKey = new Key(namespace, set, (String)key);
         } else if (key.getClass().equals(Integer.class)) {
            aerospikeKey = new Key(namespace, set, (Integer)key);
         } else if (key.getClass().equals(Long.class)) {
            aerospikeKey = new Key(namespace, set, (Long)key);
         } else {
            if (!(key instanceof byte[])) {
               throw new StageException(AerospikeConfigErrors.AEROSPIKE_16, new Object[]{key.getClass().getName()});
            }

            aerospikeKey = new Key(namespace, set, (byte[])key);
         }

         return aerospikeKey;
      } catch (AerospikeException var5) {
         throw new StageException(AerospikeConfigErrors.AEROSPIKE_17, new Object[]{var5});
      }
   }

   public List init(Stage.Info info, Target.Context context) {
      List configIssues = super.init(info, context);
      AerospikeClientConnectionUtils.verifyAerospikeConnection(this.aerospikeClientConfigBean.aerospikeClientConnection, (aerospikeError) -> {
         Stage.ConfigIssue configIssue = context.createConfigIssue("AEROSPIKE", aerospikeError.configurationName, aerospikeError.errorCode, new Object[]{aerospikeError.detailedErrorMessage});
         configIssues.add(configIssue);
      });
      AerospikeRecordExistsAction recordExistsAction = this.aerospikeClientConfigBean.aerospikeClientPolicy.writePolicy.recordExistsAction;
      boolean isNotUpdate = recordExistsAction != AerospikeRecordExistsAction.UPDATE && recordExistsAction != AerospikeRecordExistsAction.UPDATE_ONLY;
      ConfigIssue configIssue;
      if (isNotUpdate && this.aerospikeClientConfigBean.mergeMapBins) {
         configIssue = context.createConfigIssue("DATA", "mergeMapBins", AerospikeConfigErrors.AEROSPIKE_14, new Object[0]);
         configIssues.add(configIssue);
      }

      if (isNotUpdate && this.aerospikeClientConfigBean.appendListBins) {
         configIssue = context.createConfigIssue("DATA", "appendListBins", AerospikeConfigErrors.AEROSPIKE_15, new Object[0]);
         configIssues.add(configIssue);
      }

      Value.UseBoolBin = true;
      if (configIssues.isEmpty()) {
         this.aerospikeClient = AerospikeClientConnectionUtils.getAerospikeClient(this.aerospikeClientConfigBean.aerospikeClientConnection, this.aerospikeClientConfigBean.getClientPolicy());
         this.elVars = ((Target.Context)this.getContext()).createELVars();
         this.namespaceElEval = ((Target.Context)this.getContext()).createELEval("namespace");
         this.setElEval = ((Target.Context)this.getContext()).createELEval("set");
         this.keyElEval = ((Target.Context)this.getContext()).createELEval("key");
         this.errorRecordHandler = new DefaultErrorRecordHandler((Target.Context)this.getContext());
      }

      return configIssues;
   }

   public void destroy() {
      if (this.aerospikeClient != null) {
         this.aerospikeClient.close();
      }

      super.destroy();
   }
}

package com.streamsets.pipeline.stage.cloudstorage.destination;

import com.google.api.gax.core.CredentialsProvider;
import com.google.cloud.storage.Blob;
import com.google.cloud.storage.BlobId;
import com.google.cloud.storage.BlobInfo;
import com.google.cloud.storage.Storage;
import com.google.cloud.storage.StorageException;
import com.google.cloud.storage.StorageOptions;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Multimap;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.EventRecord;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.BaseTarget;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.config.WholeFileExistsAction;
import com.streamsets.pipeline.lib.el.ELUtils;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;
import com.streamsets.pipeline.lib.event.WholeFileProcessedEvent;
import com.streamsets.pipeline.lib.generator.DataGenerator;
import com.streamsets.pipeline.lib.generator.DataGeneratorException;
import com.streamsets.pipeline.lib.io.fileref.FileRefStreamCloseEventHandler;
import com.streamsets.pipeline.stage.cloudstorage.lib.Errors;
import com.streamsets.pipeline.stage.cloudstorage.lib.GCSEvents;
import com.streamsets.pipeline.stage.cloudstorage.lib.GcsUtil;
import com.streamsets.pipeline.stage.cloudstorage.lib.resilience.GCSRetryPolicy;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.channels.Channels;
import java.time.ZoneId;
import java.util.Calendar;
import java.util.Collection;
import java.util.Date;
import java.util.List;
import java.util.TimeZone;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.zip.GZIPOutputStream;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class GoogleCloudStorageTarget extends BaseTarget {
   private static final Logger LOG = LoggerFactory.getLogger(GoogleCloudStorageTarget.class);
   private static final String PARTITION_TEMPLATE = "partitionTemplate";
   private static final String TIME_DRIVER = "timeDriverTemplate";
   private final GCSTargetConfig gcsTargetConfig;
   private GCSRetryPolicy retryPolicy;
   private Storage storage;
   private ELVars elVars;
   private ELEval partitionEval;
   private ELEval fileNameEval;
   private ELEval timeDriverElEval;
   private CredentialsProvider credentialsProvider;
   private Calendar calendar;
   private ErrorRecordHandler errorRecordHandler;
   private final String eventName = "GCS-Write";

   public GoogleCloudStorageTarget(GCSTargetConfig gcsTargetConfig) {
      this.gcsTargetConfig = gcsTargetConfig;
      this.retryPolicy = new GCSRetryPolicy("GCS-Write", gcsTargetConfig.numberOfRetries, gcsTargetConfig.retryInterval);
   }

   protected List init() {
      List issues = this.gcsTargetConfig.init(this.getContext(), super.init());
      this.gcsTargetConfig.credentials.getCredentialsProvider(this.getContext(), issues).ifPresent((p) -> {
         this.credentialsProvider = p;
      });
      this.elVars = ((Target.Context)this.getContext()).createELVars();
      this.timeDriverElEval = ((Target.Context)this.getContext()).createELEval("timeDriverTemplate");
      this.partitionEval = ((Target.Context)this.getContext()).createELEval("partitionTemplate");
      this.calendar = Calendar.getInstance(TimeZone.getTimeZone(ZoneId.of(this.gcsTargetConfig.timeZoneID)));
      if (issues.isEmpty()) {
         try {
            if (this.credentialsProvider != null && this.credentialsProvider.getCredentials() != null) {
               this.storage = (Storage)((StorageOptions.Builder)StorageOptions.newBuilder().setCredentials(this.credentialsProvider.getCredentials())).build().getService();
            } else {
               issues.add(((Target.Context)this.getContext()).createConfigIssue(com.streamsets.pipeline.stage.pubsub.lib.Groups.CREDENTIALS.name(), "gcsTargetConfig.credentials.connection.credentialsProvider", Errors.GCS_13, new Object[0]));
            }
         } catch (IOException var3) {
            issues.add(((Target.Context)this.getContext()).createConfigIssue(com.streamsets.pipeline.stage.pubsub.lib.Groups.CREDENTIALS.name(), "gcsTargetConfig.credentials.connection.credentialsProvider", Errors.GCS_01, new Object[]{var3}));
         }
      }

      if (this.gcsTargetConfig.dataFormat == DataFormat.WHOLE_FILE) {
         this.fileNameEval = ((Target.Context)this.getContext()).createELEval("fileNameEL");
      }

      this.errorRecordHandler = new DefaultErrorRecordHandler((Target.Context)this.getContext());
      return issues;
   }

   public void destroy() {
      super.destroy();
   }

   public void write(Batch batch) throws StageException {
      String pathExpression = GcsUtil.normalizePrefix(this.gcsTargetConfig.commonPrefix) + this.gcsTargetConfig.partitionTemplate;
      if (this.gcsTargetConfig.dataFormat == DataFormat.WHOLE_FILE) {
         this.handleWholeFileFormat(batch, this.elVars);
      } else {
         Multimap pathToRecordMap = ELUtils.partitionBatchByExpression(this.partitionEval, this.elVars, pathExpression, this.timeDriverElEval, this.elVars, this.gcsTargetConfig.timeDriverTemplate, Calendar.getInstance(TimeZone.getTimeZone(ZoneId.of(this.gcsTargetConfig.timeZoneID))), batch);
         pathToRecordMap.keySet().forEach((path) -> {
            Collection records = pathToRecordMap.get(path);
            String fileName = GcsUtil.normalizePrefix(path) + this.gcsTargetConfig.fileNamePrefix + '_' + UUID.randomUUID();
            if (StringUtils.isNotEmpty(this.gcsTargetConfig.fileNameSuffix)) {
               fileName = fileName + "." + this.gcsTargetConfig.fileNameSuffix;
            }

            try {
               ByteArrayOutputStream bOut = new ByteArrayOutputStream();
               OutputStream os = bOut;
               if (this.gcsTargetConfig.compress) {
                  fileName = fileName + ".gz";
                  os = new GZIPOutputStream(bOut);
               }

               BlobId blobId = BlobId.of(this.gcsTargetConfig.bucketTemplate, fileName);
               BlobInfo blobInfo = BlobInfo.newBuilder(blobId).setContentType(this.getContentType()).build();
               AtomicInteger recordsWithoutErrors = new AtomicInteger(0);

               try {
                  DataGenerator dg = this.gcsTargetConfig.dataGeneratorFormatConfig.getDataGeneratorFactory().getGenerator((OutputStream)os);

                  try {
                     records.forEach((record) -> {
                        try {
                           this.writeRecord(dg, record);
                        } catch (Exception var5) {
                           throw new StageException(Errors.GCS_12, new Object[]{"GCS-Write", var5.toString(), var5});
                        }

                        recordsWithoutErrors.incrementAndGet();
                     });
                  } catch (Throwable var15) {
                     if (dg != null) {
                        try {
                           dg.close();
                        } catch (Throwable var14) {
                           var15.addSuppressed(var14);
                        }
                     }

                     throw var15;
                  }

                  if (dg != null) {
                     dg.close();
                  }
               } catch (IOException var16) {
                  LOG.error("Error happened when creating Output stream", var16);
                  records.forEach((record) -> {
                     this.errorRecordHandler.onError(new OnRecordErrorException(record, Errors.GCS_08, new Object[]{var16}));
                  });
               } catch (Exception var17) {
                  throw new StageException(Errors.GCS_12, new Object[]{"GCS-Write", var17.toString(), var17});
               }

               try {
                  if (recordsWithoutErrors.get() > 0) {
                     AtomicReference blob = this.createBlob(blobInfo, bOut);
                     GCSEvents.GCS_OBJECT_WRITTEN.create((Target.Context)this.getContext()).with("bucket", ((Blob)blob.get()).getBucket()).with("objectKey", ((Blob)blob.get()).getName()).with("recordCount", recordsWithoutErrors.longValue()).createAndSend();
                  }
               } catch (StorageException var13) {
                  LOG.error("Error happened when writing to Output stream", var13);
                  records.forEach((record) -> {
                     this.errorRecordHandler.onError(new OnRecordErrorException(record, Errors.GCS_09, new Object[]{var13}));
                  });
               }
            } catch (IOException var18) {
               LOG.error("Error happened when creating Output stream", var18);
               records.forEach((record) -> {
                  this.errorRecordHandler.onError(new OnRecordErrorException(record, Errors.GCS_08, new Object[]{var18}));
               });
            } catch (Exception var19) {
               throw new StageException(Errors.GCS_12, new Object[]{"GCS-Write", var19.toString(), var19});
            }

         });
      }

   }

   private void handleWholeFileFormat(Batch batch, ELVars elVars) {
      batch.getRecords().forEachRemaining((record) -> {
         RecordEL.setRecordInContext(elVars, record);
         TimeEL.setCalendarInContext(elVars, this.calendar);

         try {
            Date recordDate = ELUtils.getRecordTime(this.timeDriverElEval, elVars, this.gcsTargetConfig.timeDriverTemplate, record);
            TimeNowEL.setTimeNowInContext(elVars, recordDate);
            String path = (String)this.partitionEval.eval(elVars, this.gcsTargetConfig.partitionTemplate, String.class);
            String fileName = (String)this.fileNameEval.eval(elVars, this.gcsTargetConfig.dataGeneratorFormatConfig.fileNameEL, String.class);
            String filePath = GcsUtil.normalizePrefix(GcsUtil.normalizePrefix(this.gcsTargetConfig.commonPrefix) + path) + fileName;
            BlobId blobId = BlobId.of(this.gcsTargetConfig.bucketTemplate, filePath);
            BlobInfo blobInfo = BlobInfo.newBuilder(blobId).build();
            Blob blob = this.storage.get(blobId);
            if (blob != null && this.gcsTargetConfig.dataGeneratorFormatConfig.wholeFileExistsAction == WholeFileExistsAction.TO_ERROR) {
               this.errorRecordHandler.onError(new OnRecordErrorException(record, Errors.GCS_03, new Object[]{filePath}));
               return;
            }

            EventRecord eventRecord = WholeFileProcessedEvent.FILE_TRANSFER_COMPLETE_EVENT.create((Target.Context)this.getContext()).with("sourceFileInfo", record.get("/fileInfo").getValueAsMap()).withStringMap("targetFileInfo", ImmutableMap.of("bucket", blobId.getBucket(), "objectKey", blobId.getName())).create();
            FileRefStreamCloseEventHandler fileRefStreamCloseEventHandler = new FileRefStreamCloseEventHandler(eventRecord);
            boolean errorHappened = false;

            try {
               DataGenerator dg = this.gcsTargetConfig.dataGeneratorFormatConfig.getDataGeneratorFactory().getGenerator(Channels.newOutputStream(this.storage.writer(blobInfo, new Storage.BlobWriteOption[0])), fileRefStreamCloseEventHandler);

               try {
                  this.writeRecord(dg, record);
               } catch (Throwable var17) {
                  if (dg != null) {
                     try {
                        dg.close();
                     } catch (Throwable var16) {
                        var17.addSuppressed(var16);
                     }
                  }

                  throw var17;
               }

               if (dg != null) {
                  dg.close();
               }
            } catch (DataGeneratorException | IOException var18) {
               LOG.error("Error happened when Writing to Output stream", var18);
               this.errorRecordHandler.onError(new OnRecordErrorException(record, Errors.GCS_02, new Object[]{record.getHeader().getSourceId(), var18}));
               errorHappened = true;
            } catch (Exception var19) {
               throw new StageException(Errors.GCS_12, new Object[]{"GCS-Write", var19.toString(), var19});
            }

            if (!errorHappened) {
               ((Target.Context)this.getContext()).toEvent(eventRecord);
            }
         } catch (ELEvalException var20) {
            LOG.error("Error happened when evaluating Expressions", var20);
            this.errorRecordHandler.onError(new OnRecordErrorException(record, Errors.GCS_04, new Object[]{var20}));
         } catch (OnRecordErrorException var21) {
            LOG.error("Error happened when evaluating Expressions", var21);
            this.errorRecordHandler.onError(var21);
         }

      });
   }

   private String getContentType() {
      switch (this.gcsTargetConfig.dataFormat) {
         case JSON:
            return "text/json";
         default:
            return null;
      }
   }

   AtomicReference createBlob(BlobInfo blobInfo, ByteArrayOutputStream bOut) throws Exception {
      AtomicReference blob = new AtomicReference();
      this.retryPolicy.retry(() -> {
         blob.set(this.storage.create(blobInfo, bOut.toByteArray(), new Storage.BlobTargetOption[0]));
      });
      return blob;
   }

   void writeRecord(DataGenerator dg, Record record) throws Exception {
      this.retryPolicy.retry(() -> {
         try {
            dg.write(record);
         } catch (IOException | DataGeneratorException var4) {
            LOG.error("Error writing record {}. Reason: ", record.getHeader().getSourceId(), var4);
            this.errorRecordHandler.onError(new OnRecordErrorException(record, Errors.GCS_02, new Object[]{record.getHeader().getSourceId(), var4}));
         }

      });
   }
}

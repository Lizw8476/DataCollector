package com.streamsets.pipeline.stage.destination.s3;

import com.amazonaws.AmazonClientException;
import com.amazonaws.services.s3.transfer.TransferManager;
import com.amazonaws.services.s3.transfer.TransferManagerBuilder;
import com.google.common.base.Preconditions;
import com.google.common.base.Strings;
import com.google.common.collect.ArrayListMultimap;
import com.google.common.collect.Multimap;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.BaseTarget;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.api.service.dataformats.DataFormatGeneratorService;
import com.streamsets.pipeline.lib.el.ELUtils;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.common.s3.FileHelper;
import java.io.IOException;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.TimeZone;
import java.util.concurrent.Executors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AmazonS3Target extends BaseTarget {
   private static final Logger LOG = LoggerFactory.getLogger(AmazonS3Target.class);
   private final S3TargetConfigBean s3TargetConfigBean;
   private final String bucketTemplate;
   private final String partitionTemplate;
   private final String timeDriverTemplate;
   private FileHelper fileHelper;
   private TransferManager transferManager;
   private ELEval bucketEval;
   private ELEval partitionEval;
   private ELEval timeDriverEval;
   private ELVars elVars;
   private Calendar calendar;
   private final boolean isErrorStage;
   private ErrorRecordHandler errorRecordHandler;

   public AmazonS3Target(S3TargetConfigBean s3TargetConfigBean, boolean isErrorStage) {
      this.s3TargetConfigBean = s3TargetConfigBean;
      this.partitionTemplate = s3TargetConfigBean.partitionTemplate == null ? "" : s3TargetConfigBean.partitionTemplate;
      this.timeDriverTemplate = s3TargetConfigBean.timeDriverTemplate == null ? "" : s3TargetConfigBean.timeDriverTemplate;
      this.bucketTemplate = s3TargetConfigBean.s3Config.bucketTemplate;
      this.isErrorStage = isErrorStage;
   }

   public List init() {
      List issues = this.s3TargetConfigBean.init(this.getContext(), super.init(), this.isErrorStage);
      this.elVars = ((Target.Context)this.getContext()).createELVars();
      this.bucketEval = ((Target.Context)this.getContext()).createELEval("bucketTemplate");
      this.partitionEval = ((Target.Context)this.getContext()).createELEval("partitionTemplate");
      this.timeDriverEval = ((Target.Context)this.getContext()).createELEval("timeDriverTemplate");
      this.calendar = Calendar.getInstance(TimeZone.getTimeZone(ZoneId.of(this.s3TargetConfigBean.timeZoneID)));
      this.transferManager = TransferManagerBuilder.standard().withS3Client(this.s3TargetConfigBean.s3Config.getS3Client()).withExecutorFactory(() -> {
         return Executors.newFixedThreadPool(this.s3TargetConfigBean.tmConfig.threadPoolSize);
      }).withMinimumUploadPartSize(this.s3TargetConfigBean.tmConfig.minimumUploadPartSize).withMultipartUploadThreshold(this.s3TargetConfigBean.tmConfig.multipartUploadThreshold).build();
      TimeEL.setCalendarInContext(this.elVars, this.calendar);
      TimeNowEL.setTimeNowInContext(this.elVars, new Date());
      if (!this.bucketTemplate.contains("${") && this.bucketTemplate.contains("/")) {
         issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.S3.name(), "s3TargetConfigBean.s3Config.bucketTemplate", Errors.S3_07, new Object[0]));
      }

      if (this.partitionTemplate.contains("${")) {
         ELUtils.validateExpression(this.partitionTemplate, this.getContext(), Groups.S3.getLabel(), "s3TargetConfigBean.partitionTemplate", Errors.S3_03, issues);
      }

      if (this.timeDriverTemplate.contains("${")) {
         ELUtils.validateExpression(this.timeDriverTemplate, this.getContext(), Groups.S3.getLabel(), "s3TargetConfigBean.timeDriverTemplate", Errors.S3_04, issues);
      }

      if (!this.isErrorStage && ((DataFormatGeneratorService)((Target.Context)this.getContext()).getService(DataFormatGeneratorService.class)).isWholeFileFormat()) {
         this.fileHelper = new WholeFileHelper((Target.Context)this.getContext(), this.s3TargetConfigBean, this.transferManager, issues);
      } else {
         this.fileHelper = new DefaultFileHelper((Target.Context)this.getContext(), this.s3TargetConfigBean, this.transferManager, this.isErrorStage);
      }

      this.errorRecordHandler = new DefaultErrorRecordHandler((Target.Context)this.getContext());
      return issues;
   }

   public void destroy() {
      this.s3TargetConfigBean.destroy();
      if (this.transferManager != null) {
         this.transferManager.shutdownNow(false);
      }

      super.destroy();
   }

   public void write(Batch batch) throws StageException {
      Multimap partitions = this.partitionBatch(batch);

      try {
         List uploads = new ArrayList();
         Iterator var4 = partitions.keySet().iterator();

         while(var4.hasNext()) {
            Partition partition = (Partition)var4.next();
            List partitionUploads = this.fileHelper.handle(partitions.get(partition).iterator(), partition.bucket, this.getKeyPrefix(partition.path));
            uploads.addAll(partitionUploads);
         }

         var4 = uploads.iterator();

         while(var4.hasNext()) {
            UploadMetadata upload = (UploadMetadata)var4.next();

            try {
               upload.getUpload().waitForCompletion();
               if (!this.isErrorStage) {
                  this.propagateEvents(upload.getEvents());
               }
            } catch (InterruptedException | AmazonClientException var7) {
               LOG.error(ErrorLogFormatter.formatException(Errors.S3_21, var7, new Object[]{var7.getMessage()}));
               if (!(var7 instanceof AmazonClientException) || !var7.toString().contains("The specified bucket does not exist")) {
                  throw new StageException(Errors.S3_21, new Object[]{var7.toString(), var7});
               }

               this.errorRecordHandler.onError(upload.getRecords(), new StageException(Errors.S3_21, new Object[]{var7.toString()}));
            }
         }

      } catch (IOException var8) {
         LOG.error(ErrorLogFormatter.formatException(Errors.S3_21, var8, new Object[]{var8.getMessage()}));
         throw new StageException(Errors.S3_21, new Object[]{var8.toString(), var8});
      }
   }

   private String getKeyPrefix(String partition) {
      String keyPrefix = this.s3TargetConfigBean.s3Config.commonPrefix;
      if (!partition.isEmpty()) {
         keyPrefix = keyPrefix + partition;
         if (!partition.endsWith(this.s3TargetConfigBean.s3Config.delimiter)) {
            keyPrefix = keyPrefix + this.s3TargetConfigBean.s3Config.delimiter;
         }
      }

      if (this.s3TargetConfigBean.fileNamePrefix != null && !this.s3TargetConfigBean.fileNamePrefix.isEmpty()) {
         keyPrefix = keyPrefix + this.s3TargetConfigBean.fileNamePrefix + "-";
      }

      return keyPrefix;
   }

   public Multimap partitionBatch(Batch batch) throws StageException {
      Multimap partitions = ArrayListMultimap.create();
      Iterator batchIterator = batch.getRecords();

      while(batchIterator.hasNext()) {
         Record record = (Record)batchIterator.next();
         RecordEL.setRecordInContext(this.elVars, record);
         Date recordTime = ELUtils.getRecordTime(this.timeDriverEval, this.elVars, this.timeDriverTemplate, record);
         this.calendar.setTime(recordTime);
         TimeEL.setCalendarInContext(this.elVars, this.calendar);
         TimeNowEL.setTimeNowInContext(this.elVars, recordTime);

         try {
            String bucketName = (String)this.bucketEval.eval(this.elVars, this.bucketTemplate, String.class);
            String pathName = (String)this.partitionEval.eval(this.elVars, this.partitionTemplate, String.class);
            if (Strings.isNullOrEmpty(bucketName)) {
               throw new OnRecordErrorException(record, Errors.S3_01, new Object[]{record.getHeader().getSourceId()});
            }

            if (bucketName.contains("/")) {
               throw new OnRecordErrorException(record, Errors.S3_07, new Object[]{record.getHeader().getSourceId()});
            }

            LOG.debug("Evaluated record '{}' to bucket '{}' and partition '{}'", new Object[]{record.getHeader().getSourceId(), bucketName, pathName});
            partitions.put(new Partition(bucketName, pathName), record);
         } catch (OnRecordErrorException var8) {
            this.errorRecordHandler.onError(var8);
         } catch (ELEvalException var9) {
            LOG.error("Failed to evaluate expression: {}", var9.getMessage(), var9);
            throw new StageException(var9.getErrorCode(), var9.getParams());
         }
      }

      return partitions;
   }

   protected void propagateEvents(List events) {
      Target.Context var10001 = (Target.Context)this.getContext();
      Objects.requireNonNull(var10001);
      events.forEach(var10001::toEvent);
   }

   private static class Partition {
      final String bucket;
      final String path;

      public Partition(String bucket, String path) {
         this.bucket = (String)Preconditions.checkNotNull(bucket);
         this.path = (String)Preconditions.checkNotNull(path);
      }

      public boolean equals(Object o) {
         Partition other = (Partition)o;
         return this.bucket.equals(other.bucket) && this.path.equals(other.path);
      }

      public int hashCode() {
         return com.google.common.base.Objects.hashCode(new Object[]{this.bucket, this.path});
      }
   }
}

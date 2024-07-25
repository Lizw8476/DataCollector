package com.streamsets.pipeline.stage.executor.s3;

import com.amazonaws.services.s3.model.CopyObjectRequest;
import com.amazonaws.services.s3.model.GetObjectTaggingRequest;
import com.amazonaws.services.s3.model.GetObjectTaggingResult;
import com.amazonaws.services.s3.model.MetadataDirective;
import com.amazonaws.services.s3.model.ObjectTagging;
import com.amazonaws.services.s3.model.SetObjectTaggingRequest;
import com.amazonaws.services.s3.model.Tag;
import com.amazonaws.services.s3.transfer.TransferManager;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.stage.common.s3.FileHelper;
import com.streamsets.pipeline.stage.executor.s3.config.AmazonS3ExecutorConfig;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class ExecutorFileHelper extends FileHelper {
   private static final Logger LOG = LoggerFactory.getLogger(ExecutorFileHelper.class);
   private final AmazonS3ExecutorConfig s3ExecutorConfig;
   private final ELEvaluator evaluator;

   ExecutorFileHelper(Target.Context context, AmazonS3ExecutorConfig s3ExecutorConfig, ELEvaluator evaluator) {
      super(context, s3ExecutorConfig.s3Config, s3ExecutorConfig.sseConfig, s3ExecutorConfig.taskConfig.tags, null);
      this.s3ExecutorConfig = s3ExecutorConfig;
      this.evaluator = evaluator;
   }

   public List handle(Iterator recordIterator, String b, String k) throws IOException, StageException {
      while(recordIterator.hasNext()) {
         Record record = (Record)recordIterator.next();
         ELVars variables = this.context.createELVars();
         RecordEL.setRecordInContext(variables, record);

         try {
            String bucket = this.evaluator.evaluate(record, "bucketTemplate", variables, this.s3ExecutorConfig.s3Config.bucketTemplate);
            String objectPath = this.evaluator.evaluate(record, "objectPath", variables, this.s3ExecutorConfig.taskConfig.objectPath);
            if (bucket.isEmpty()) {
               throw new OnRecordErrorException(record, Errors.S3_EXECUTOR_0003, new Object[0]);
            }

            if (bucket.contains("/")) {
               throw new OnRecordErrorException(record, Errors.S3_EXECUTOR_0005, new Object[0]);
            }

            if (objectPath.isEmpty()) {
               throw new OnRecordErrorException(record, Errors.S3_EXECUTOR_0004, new Object[0]);
            }

            LOG.debug("Working on {}:{}", bucket, objectPath);
            switch (this.s3ExecutorConfig.taskConfig.taskType) {
               case CREATE_NEW_OBJECT:
                  this.createNewObject(record, variables, bucket, objectPath);
                  break;
               case COPY_OBJECT:
                  this.copyObject(record, variables, bucket, objectPath);
                  break;
               case CHANGE_EXISTING_OBJECT:
                  this.changeExistingObject(record, variables, bucket, objectPath);
                  break;
               default:
                  throw new StageException(Errors.S3_EXECUTOR_0000, new Object[]{"Unknown task type: " + this.s3ExecutorConfig.taskConfig.taskType});
            }
         } catch (OnRecordErrorException var8) {
            this.errorRecordHandler.onError(var8);
         } catch (Exception var9) {
            LOG.error("Can't execute S3 operation", var9);
            this.errorRecordHandler.onError(new OnRecordErrorException(record, Errors.S3_EXECUTOR_0000, new Object[]{var9.toString()}));
         }
      }

      return null;
   }

   private void createNewObject(Record record, ELVars variables, String bucket, String objectPath) throws OnRecordErrorException {
      String content = this.evaluator.evaluate(record, "content", variables, this.s3ExecutorConfig.taskConfig.content);
      this.s3ExecutorConfig.s3Config.getS3Client().putObject(bucket, objectPath, new ByteArrayInputStream(content.getBytes()), this.getObjectMetadata());
      Events.FILE_CREATED.create(this.context).with("object_key", objectPath).createAndSend();
   }

   private void copyObject(Record record, ELVars variables, String bucket, String objectPath) throws StageException {
      String newLocation = this.evaluator.evaluate(record, "copyTargetLocation", variables, this.s3ExecutorConfig.taskConfig.copyTargetLocation);
      this.s3ExecutorConfig.s3Config.getS3Client().copyObject((new CopyObjectRequest(bucket, objectPath, bucket, newLocation)).withNewObjectMetadata(this.getObjectMetadata()).withMetadataDirective(MetadataDirective.COPY));
      if (this.s3ExecutorConfig.taskConfig.dropAfterCopy) {
         this.s3ExecutorConfig.s3Config.getS3Client().deleteObject(bucket, objectPath);
      }

      Events.FILE_COPIED.create(this.context).with("object_key", newLocation).createAndSend();
   }

   private void changeExistingObject(Record record, ELVars variables, String bucket, String objectPath) throws OnRecordErrorException {
      if (!this.tags.isEmpty()) {
         List newTags = new ArrayList();
         Iterator var6 = this.tags.entrySet().iterator();

         while(var6.hasNext()) {
            Map.Entry entry = (Map.Entry)var6.next();
            newTags.add(new Tag(this.evaluator.evaluate(record, "tags", variables, (String)entry.getKey()), this.evaluator.evaluate(record, "tags", variables, (String)entry.getValue())));
         }

         GetObjectTaggingResult previousTags = this.s3ExecutorConfig.s3Config.getS3Client().getObjectTagging(new GetObjectTaggingRequest(bucket, objectPath));
         newTags.addAll(previousTags.getTagSet());
         this.s3ExecutorConfig.s3Config.getS3Client().setObjectTagging(new SetObjectTaggingRequest(bucket, objectPath, new ObjectTagging(newTags)));
         Events.FILE_CHANGED.create(this.context).with("object_key", objectPath).createAndSend();
      }

   }

   public interface ELEvaluator {
      String evaluate(Record var1, String var2, ELVars var3, String var4);
   }
}

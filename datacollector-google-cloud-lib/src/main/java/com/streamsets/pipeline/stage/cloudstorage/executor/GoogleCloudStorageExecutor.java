package com.streamsets.pipeline.stage.cloudstorage.executor;

import com.google.api.gax.core.CredentialsProvider;
import com.google.cloud.storage.Storage;
import com.google.cloud.storage.StorageOptions;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.BaseExecutor;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.stage.cloudstorage.executor.domain.GroupTab;
import com.streamsets.pipeline.stage.cloudstorage.executor.domain.TaskType;
import com.streamsets.pipeline.stage.cloudstorage.executor.engine.GoogleCloudStorage;
import com.streamsets.pipeline.stage.cloudstorage.executor.entity.BlobObject;
import com.streamsets.pipeline.stage.cloudstorage.executor.entity.BlobObjectConfig;
import com.streamsets.pipeline.stage.cloudstorage.executor.property.ConfigNames;
import com.streamsets.pipeline.stage.cloudstorage.executor.property.Errors;
import com.streamsets.pipeline.stage.cloudstorage.executor.property.EventAttribute;
import com.streamsets.pipeline.stage.cloudstorage.executor.property.Events;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class GoogleCloudStorageExecutor extends BaseExecutor {
   private static final Logger LOG = LoggerFactory.getLogger(GoogleCloudStorageExecutor.class);
   private final GoogleCloudStorageExecutorConfig config;
   private GoogleCloudStorage googleCloudStorage;
   private CredentialsProvider credentialsProvider;
   private final Map templates = new HashMap();
   private ErrorRecordHandler errorRecordHandler;

   public GoogleCloudStorageExecutor(GoogleCloudStorageExecutorConfig config) {
      this.config = config;
   }

   protected List init() {
      List issues = new ArrayList();
      this.getConfig().init(this.getContext(), issues);
      this.validate(issues);
      this.setup(issues);
      return issues;
   }

   private void validate(List issues) {
      switch (this.config.taskConfig.task) {
         case CREATE_OBJECT:
            this.validateEL(GroupTab.TASK, "bucket", this.getConfig().taskConfig.bucket, issues);
            this.validateEL(GroupTab.TASK, "object", this.config.taskConfig.object, issues);
            this.validateEL(GroupTab.TASK, "content", this.config.taskConfig.content, issues);
            break;
         case COPY_OBJECT:
         case MOVE_OBJECT:
            this.validateEL(GroupTab.TASK, "sourceBucket", this.config.taskConfig.sourceBucket, issues);
            this.validateEL(GroupTab.TASK, "sourceObject", this.config.taskConfig.sourceObject, issues);
            this.validateEL(GroupTab.TASK, "targetBucket", this.config.taskConfig.targetBucket, issues);
            this.validateEL(GroupTab.TASK, "targetObject", this.config.taskConfig.targetObject, issues);
            break;
         case CHANGE_OBJECT:
            this.validateEL(GroupTab.TASK, "bucket", this.getConfig().taskConfig.bucket, issues);
            this.validateEL(GroupTab.TASK, "object", this.config.taskConfig.object, issues);
            break;
         default:
            issues.add(((Target.Context)this.getContext()).createConfigIssue(GroupTab.TASK.name(), "task", Errors.GCSE_004, new Object[0]));
      }

      if (this.config.taskConfig.metadata != null) {
         Iterator var2 = this.config.taskConfig.metadata.entrySet().iterator();

         while(var2.hasNext()) {
            Map.Entry metadatum = (Map.Entry)var2.next();
            this.validateEL(GroupTab.TASK, "metadata", "metadata.key", (String)metadatum.getKey(), issues);
            this.validateEL(GroupTab.TASK, "metadata", "metadata.value", (String)metadatum.getValue(), issues);
         }
      }

   }

   private void setup(List issues) {
      try {
         this.getConfig().credentialsConfig.getCredentialsProvider(this.getContext(), issues).ifPresent((provider) -> {
            this.credentialsProvider = provider;
         });
         Storage storage = (Storage)((StorageOptions.Builder)StorageOptions.newBuilder().setCredentials(this.credentialsProvider.getCredentials())).build().getService();
         this.googleCloudStorage = new GoogleCloudStorage(storage);
      } catch (NullPointerException | IOException var3) {
         issues.add(((Target.Context)this.getContext()).createConfigIssue(GroupTab.CREDENTIALS.name(), "credentialsProvider", Errors.GCSE_002, new Object[]{var3}));
      }

      this.errorRecordHandler = new DefaultErrorRecordHandler((Target.Context)this.getContext());
   }

   public void write(Batch batch) throws StageException {
      batch.getRecords().forEachRemaining((record) -> {
         this.processRecord(record);
      });
   }

   private void processRecord(Record record) throws StageException {
      ELVars variables = ((Target.Context)this.getContext()).createELVars();
      RecordEL.setRecordInContext(variables, record);

      try {
         switch (this.config.taskConfig.task) {
            case CREATE_OBJECT:
               this.createObject(record, variables);
               break;
            case COPY_OBJECT:
               this.copyObject(record, variables);
               break;
            case MOVE_OBJECT:
               this.moveObject(record, variables);
               break;
            case CHANGE_OBJECT:
               this.changeObject(record, variables);
         }
      } catch (OnRecordErrorException var4) {
         LOG.debug(String.format("Error processing task %s on record %s", this.config.taskConfig.task.name(), record), var4);
         this.errorRecordHandler.onError(new OnRecordErrorException(record, var4.getErrorCode(), var4.getParams()));
      } catch (Exception var5) {
         LOG.error(String.format("Exception running task %s on record %s ", this.config.taskConfig.task.name(), record), var5);
         this.errorRecordHandler.onError(new OnRecordErrorException(record, Errors.GCSE_009, new Object[]{this.config.taskConfig.task.name(), var5.toString()}));
      }

   }

   private void createObject(Record record, ELVars variables) throws OnRecordErrorException {
      BlobObject blobObject = this.buildResolvedObject(record, variables, this.buildNewObject(), ConfigNames.objectConfig);
      this.googleCloudStorage.createObject(blobObject);
      LOG.debug(String.format("Created blob '%s'", blobObject));
      this.buildObjectCreatedEvent(blobObject);
   }

   private void copyObject(Record record, ELVars variables) throws OnRecordErrorException {
      BlobObject sourceBlobObject = this.buildResolvedObject(record, variables, this.buildSourceObject(), ConfigNames.sourceObjectConfig);
      BlobObject targetBlobObject = this.buildResolvedObject(record, variables, this.buildTargetObject(), ConfigNames.targetObjectConfig);
      this.googleCloudStorage.copyObject(sourceBlobObject, targetBlobObject);
      LOG.debug(String.format("Copied blob '%s' to blob '%s'", sourceBlobObject, targetBlobObject));
      this.buildObjectCopiedEvent(sourceBlobObject, targetBlobObject);
   }

   private void moveObject(Record record, ELVars variables) throws OnRecordErrorException {
      BlobObject sourceBlobObject = this.buildResolvedObject(record, variables, this.buildSourceObject(), ConfigNames.sourceObjectConfig);
      BlobObject targetBlobObject = this.buildResolvedObject(record, variables, this.buildTargetObject(), ConfigNames.targetObjectConfig);
      this.googleCloudStorage.moveObject(sourceBlobObject, targetBlobObject);
      LOG.debug(String.format("Moved blob '%s' to blob '%s'", sourceBlobObject, targetBlobObject));
      this.buildObjectMovedEvent(sourceBlobObject, targetBlobObject);
   }

   public void changeObject(Record record, ELVars variables) throws OnRecordErrorException {
      BlobObject blobObject = this.buildResolvedObject(record, variables, this.buildOldObject(), ConfigNames.objectConfig);
      this.googleCloudStorage.changeObject(blobObject);
      LOG.debug(String.format("Changed metadata of blob '%s'", blobObject));
      this.buildObjectChangedEvent(blobObject);
   }

   private BlobObject buildNewObject() {
      return new BlobObject(this.config.taskConfig.bucket, this.config.taskConfig.object, this.config.taskConfig.content, this.config.taskConfig.metadata);
   }

   private BlobObject buildOldObject() {
      return new BlobObject(this.config.taskConfig.bucket, this.config.taskConfig.object, this.config.taskConfig.metadata);
   }

   private BlobObject buildSourceObject() {
      return new BlobObject(this.config.taskConfig.sourceBucket, this.config.taskConfig.sourceObject, this.config.taskConfig.metadata);
   }

   private BlobObject buildTargetObject() {
      return new BlobObject(this.config.taskConfig.targetBucket, this.config.taskConfig.targetObject, this.config.taskConfig.metadata);
   }

   private BlobObject buildResolvedObject(Record record, ELVars variables, BlobObject blobObject, BlobObjectConfig blobObjectConfig) {
      String bucketResolved = this.evaluateEL(record, blobObjectConfig.bucketConfig, variables, blobObject.getBucket());
      if (bucketResolved.isEmpty()) {
         throw new OnRecordErrorException(record, Errors.GCSE_005, new Object[]{blobObject.getBucket()});
      } else {
         String objectResolved = this.evaluateEL(record, blobObjectConfig.objectConfig, variables, blobObject.getObject());
         if (objectResolved.isEmpty()) {
            throw new OnRecordErrorException(record, Errors.GCSE_006, new Object[]{blobObject.getObject()});
         } else {
            String contentResolved = null;
            if (this.templates.containsKey(blobObjectConfig.contentConfig) && blobObject.getContent() != null) {
               contentResolved = this.evaluateEL(record, blobObjectConfig.contentConfig, variables, blobObject.getContent());
            }

            if (contentResolved == null) {
               contentResolved = "";
            }

            if (this.config.taskConfig.task == TaskType.CHANGE_OBJECT && (this.config.taskConfig.metadata == null || this.config.taskConfig.metadata.isEmpty())) {
               throw new OnRecordErrorException(record, Errors.GCSE_010, new Object[0]);
            } else {
               Map metadataResolved = new LinkedHashMap();
               if (this.templates.containsKey("metadata.key") && this.templates.containsKey("metadata.value") && blobObject.getMetadata() != null) {
                  Iterator var9 = this.config.taskConfig.metadata.entrySet().iterator();

                  while(var9.hasNext()) {
                     Map.Entry metadatum = (Map.Entry)var9.next();
                     String metadatumKeyResolved = this.evaluateEL(record, blobObjectConfig.metadataConfig, "metadata.key", variables, (String)metadatum.getKey());
                     if (metadatumKeyResolved.isEmpty()) {
                        throw new OnRecordErrorException(record, Errors.GCSE_007, new Object[]{metadatum.getKey(), metadatum.getValue()});
                     }

                     String metadatumValueResolved = this.evaluateEL(record, blobObjectConfig.metadataConfig, "metadata.value", variables, (String)metadatum.getValue());
                     if (metadatumValueResolved.isEmpty()) {
                        throw new OnRecordErrorException(record, Errors.GCSE_008, new Object[]{metadatum.getKey(), metadatum.getValue()});
                     }

                     metadataResolved.put(metadatumKeyResolved, metadatumValueResolved);
                  }
               }

               LOG.debug("Processing bucket '{}' @ '{}'", objectResolved, bucketResolved);
               return new BlobObject(bucketResolved, objectResolved, contentResolved, metadataResolved);
            }
         }
      }
   }

   private void validateEL(GroupTab configGroup, String configName, String configValue, List issues) {
      this.validateEL(configGroup, configName, configName, configValue, issues);
   }

   private void validateEL(GroupTab configGroup, String configName, String configKey, String configValue, List issues) {
      try {
         this.templates.put(configKey, ((Target.Context)this.getContext()).createELEval(configName));
         if (configValue != null) {
            ((Target.Context)this.getContext()).parseEL(configValue);
         }
      } catch (ELEvalException var7) {
         issues.add(((Target.Context)this.getContext()).createConfigIssue(configGroup.name(), configName, Errors.GCSE_001, new Object[]{var7.getMessage()}));
      }

   }

   private String evaluateEL(Record record, String configName, ELVars variables, String expression) throws OnRecordErrorException {
      return this.evaluateEL(record, configName, configName, variables, expression);
   }

   private String evaluateEL(Record record, String configName, String configKey, ELVars variables, String expression) throws OnRecordErrorException {
      try {
         LOG.trace(String.format("Evaluating expression %s", configName));
         return (String)((ELEval)this.templates.get(configKey)).eval(variables, expression, String.class);
      } catch (ELEvalException var7) {
         throw new OnRecordErrorException(record, Errors.GCSE_003, new Object[]{var7.getMessage(), var7});
      }
   }

   private void buildObjectCreatedEvent(BlobObject blobObject) {
      Events.OBJECT_CREATED.create((Target.Context)this.getContext()).with(EventAttribute.OBJECT_BUCKET.getLabel(), blobObject.getBucket()).with(EventAttribute.OBJECT_NAME.getLabel(), blobObject.getObject()).createAndSend();
   }

   private void buildObjectCopiedEvent(BlobObject sourceBlobObject, BlobObject targetBlobObject) {
      Events.OBJECT_COPIED.create((Target.Context)this.getContext()).with(EventAttribute.SOURCE_OBJECT_BUCKET.getLabel(), sourceBlobObject.getBucket()).with(EventAttribute.SOURCE_OBJECT_NAME.getLabel(), sourceBlobObject.getObject()).with(EventAttribute.TARGET_OBJECT_BUCKET.getLabel(), targetBlobObject.getBucket()).with(EventAttribute.TARGET_OBJECT_NAME.getLabel(), targetBlobObject.getObject()).createAndSend();
   }

   private void buildObjectMovedEvent(BlobObject sourceBlobObject, BlobObject targetBlobObject) {
      Events.OBJECT_MOVED.create((Target.Context)this.getContext()).with(EventAttribute.SOURCE_OBJECT_BUCKET.getLabel(), sourceBlobObject.getBucket()).with(EventAttribute.SOURCE_OBJECT_NAME.getLabel(), sourceBlobObject.getObject()).with(EventAttribute.TARGET_OBJECT_BUCKET.getLabel(), targetBlobObject.getBucket()).with(EventAttribute.TARGET_OBJECT_NAME.getLabel(), targetBlobObject.getObject()).createAndSend();
   }

   private void buildObjectChangedEvent(BlobObject blobObject) {
      Events.OBJECT_CHANGED.create((Target.Context)this.getContext()).with(EventAttribute.OBJECT_BUCKET.getLabel(), blobObject.getBucket()).with(EventAttribute.OBJECT_NAME.getLabel(), blobObject.getObject()).createAndSend();
   }

   public void destroy() {
      this.config.destroy();
   }

   public GoogleCloudStorageExecutorConfig getConfig() {
      return this.config;
   }
}

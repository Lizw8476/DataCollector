package com.streamsets.pipeline.stage.pubsub.destination;

import com.google.api.core.ApiFuture;
import com.google.api.gax.batching.BatchingSettings;
import com.google.api.gax.batching.FlowControlSettings;
import com.google.api.gax.batching.FlowController;
import com.google.api.gax.batching.FlowController.LimitExceededBehavior;
import com.google.api.gax.core.CredentialsProvider;
import com.google.cloud.pubsub.v1.Publisher;
import com.google.common.base.Throwables;
import com.google.protobuf.ByteString;
import com.google.pubsub.v1.ProjectTopicName;
import com.google.pubsub.v1.PubsubMessage;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.BaseTarget;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.lib.generator.DataGenerator;
import com.streamsets.pipeline.lib.generator.DataGeneratorException;
import com.streamsets.pipeline.lib.generator.DataGeneratorFactory;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.pubsub.lib.Errors;
import com.streamsets.pipeline.stage.pubsub.lib.Groups;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.threeten.bp.Duration;

public class PubSubTarget extends BaseTarget {
   private static final Logger LOG = LoggerFactory.getLogger(PubSubTarget.class);
   private final PubSubTargetConfig conf;
   private Publisher publisher;
   private DataGeneratorFactory generatorFactory;
   private List pendingMessages = new ArrayList();
   private ErrorRecordHandler errorRecordHandler;
   private CredentialsProvider credentialsProvider;

   public PubSubTarget(PubSubTargetConfig conf) {
      this.conf = conf;
   }

   protected List init() {
      List issues = super.init();
      this.pendingMessages.clear();
      this.errorRecordHandler = new DefaultErrorRecordHandler((Target.Context)this.getContext());
      if (this.conf.dataFormatConfig.init(this.getContext(), this.conf.dataFormat, Groups.DATA_FORMAT.name(), "conf.dataFormat.", issues)) {
         this.generatorFactory = this.conf.dataFormatConfig.getDataGeneratorFactory();
      }

      ProjectTopicName topic = ProjectTopicName.of(this.conf.credentials.getProjectId(), this.conf.topicId);
      this.conf.credentials.getCredentialsProvider(this.getContext(), issues).ifPresent((p) -> {
         this.credentialsProvider = p;
      });

      try {
         FlowControlSettings.Builder flowControlSettingsBuilder = FlowControlSettings.newBuilder().setLimitExceededBehavior(this.getLimitExceededBehaviour(this.conf.limitExceededBehavior)).setMaxOutstandingElementCount(this.conf.maxOutstandingElementCount).setMaxOutstandingRequestBytes(this.conf.maxOutstandingRequestBytes);
         FlowControlSettings flowControlSettings = flowControlSettingsBuilder.build();
         BatchingSettings batchingSettings = BatchingSettings.newBuilder().setElementCountThreshold(this.conf.elementsCountThreshold).setRequestByteThreshold(this.conf.requestBytesThreshold).setDelayThreshold(Duration.ofMillis(this.conf.defaultDelayThreshold)).setIsEnabled(this.conf.batchingEnabled).setFlowControlSettings(flowControlSettings).build();
         this.publisher = Publisher.newBuilder(topic).setCredentialsProvider(this.credentialsProvider).setBatchingSettings(batchingSettings).build();
      } catch (IOException var6) {
         LOG.error(Errors.PUBSUB_07.getMessage(), new Object[]{this.conf.topicId, var6.toString(), var6});
         issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.PUBSUB.name(), "conf.topicId", Errors.PUBSUB_07, new Object[]{this.conf.topicId, var6.toString()}));
      } catch (StageException var7) {
         issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.ADVANCED.name(), "conf.limitExceededBehavior", Errors.PUBSUB_09, new Object[]{this.conf.limitExceededBehavior.getLabel(), var7.toString()}));
      }

      return issues;
   }

   public void destroy() {
      if (this.publisher != null) {
         try {
            this.publisher.shutdown();
         } catch (Exception var2) {
            LOG.warn("Error shutting down PubSub publisher: '{}'", var2.toString(), var2);
         }
      }

   }

   public void write(Batch batch) {
      this.pendingMessages.clear();
      Iterator records = batch.getRecords();

      while(records.hasNext()) {
         this.publish((Record)records.next());
      }

      int idx = 0;
      Iterator var4 = this.pendingMessages.iterator();

      while(var4.hasNext()) {
         PendingMessage pendingMessage = (PendingMessage)var4.next();

         try {
            pendingMessage.getFuture().get();
            ++idx;
         } catch (ExecutionException var9) {
            Throwable t = Throwables.getRootCause(var9);
            LOG.error(Errors.PUBSUB_08.getMessage(), t.toString(), t);
            this.errorRecordHandler.onError(new OnRecordErrorException(pendingMessage.getRecord(), Errors.PUBSUB_08, new Object[]{t.toString(), t}));
            ++idx;
         } catch (InterruptedException var10) {
            List errorRecords = new ArrayList();

            for(int i = idx; i < this.pendingMessages.size(); ++i) {
               errorRecords.add(((PendingMessage)this.pendingMessages.get(i)).getRecord());
            }

            LOG.error(Errors.PUBSUB_02.getMessage(), var10.toString(), var10);
            this.errorRecordHandler.onError(errorRecords, new StageException(Errors.PUBSUB_02, new Object[]{var10.toString(), var10}));
            Thread.currentThread().interrupt();
         }
      }

   }

   private void publish(Record record) {
      ByteArrayOutputStream os = new ByteArrayOutputStream();

      try {
         DataGenerator generator = this.generatorFactory.getGenerator(os);

         try {
            generator.write(record);
         } catch (Throwable var9) {
            if (generator != null) {
               try {
                  generator.close();
               } catch (Throwable var8) {
                  var9.addSuppressed(var8);
               }
            }

            throw var9;
         }

         if (generator != null) {
            generator.close();
         }
      } catch (DataGeneratorException | IOException var10) {
         this.errorRecordHandler.onError(new OnRecordErrorException(record, Errors.PUBSUB_06, new Object[]{var10.toString(), var10}));
         return;
      }

      ByteString data = ByteString.copyFrom(os.toByteArray());
      Map attributes = new HashMap();
      Record.Header header = record.getHeader();
      header.getAttributeNames().forEach((k) -> {
         attributes.put(k, header.getAttribute(k));
      });
      PubsubMessage message = PubsubMessage.newBuilder().setData(data).putAllAttributes(attributes).build();
      ApiFuture messageIdFuture = this.publisher.publish(message);
      this.pendingMessages.add(new PendingMessage(record, messageIdFuture));
   }

   private FlowController.LimitExceededBehavior getLimitExceededBehaviour(LimitExceededBehaviour limitExceededBehavior) {
      switch (limitExceededBehavior) {
         case BLOCK:
            return LimitExceededBehavior.Block;
         case IGNORE:
            return LimitExceededBehavior.Ignore;
         case THROW_EXCEPTION:
            return LimitExceededBehavior.ThrowException;
         default:
            throw new StageException(Errors.PUBSUB_09, new Object[]{limitExceededBehavior.getLabel()});
      }
   }

   private class PendingMessage {
      private final Record record;
      private final ApiFuture future;

      private PendingMessage(Record record, ApiFuture future) {
         this.record = record;
         this.future = future;
      }

      Record getRecord() {
         return this.record;
      }

      ApiFuture getFuture() {
         return this.future;
      }

      // $FF: synthetic method
      PendingMessage(Record x1, ApiFuture x2, Object x3) {
         this(x1, x2);
      }
   }
}

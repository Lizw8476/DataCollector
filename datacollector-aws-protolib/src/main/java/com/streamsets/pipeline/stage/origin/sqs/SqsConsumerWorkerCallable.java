package com.streamsets.pipeline.stage.origin.sqs;

import com.amazonaws.services.sqs.AmazonSQS;
import com.amazonaws.services.sqs.AmazonSQSAsync;
import com.amazonaws.services.sqs.model.DeleteMessageBatchRequest;
import com.amazonaws.services.sqs.model.DeleteMessageBatchRequestEntry;
import com.amazonaws.services.sqs.model.DeleteMessageBatchResult;
import com.amazonaws.services.sqs.model.Message;
import com.amazonaws.services.sqs.model.ReceiveMessageRequest;
import com.amazonaws.services.sqs.model.ReceiveMessageResult;
import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import com.streamsets.pipeline.api.BatchContext;
import com.streamsets.pipeline.api.DeliveryGuarantee;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.api.service.dataformats.DataFormatParserService;
import com.streamsets.pipeline.api.service.dataformats.DataParser;
import com.streamsets.pipeline.api.service.dataformats.DataParserException;
import com.streamsets.pipeline.api.service.dataformats.RecoverableDataParserException;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorInformationRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import java.time.Clock;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SqsConsumerWorkerCallable implements Callable {
   private static final Logger LOG = LoggerFactory.getLogger(SqsConsumerWorkerCallable.class);
   private static final String SQS_ATTRIBUTE_PREFIX = "sqs.";
   private static final String SQS_REGION_ATTRIBUTE = "sqs.region";
   private static final String SQS_MESSAGE_BODY_ATTRIBUTE = "sqs.body";
   private static final String SQS_MESSAGE_BODY_MD5_ATTRIBUTE = "sqs.bodyMd5";
   private static final String SQS_MESSAGE_ID_ATTRIBUTE = "sqs.messageId";
   private static final String SQS_QUEUE_NAME_PREFIX_ATTRIBUTE = "sqs.queueNamePrefix";
   private static final String SQS_QUEUE_URL_ATTRIBUTE = "sqs.queueUrl";
   private static final String SQS_MESSAGE_ATTRIBUTE_PREFIX = "sqs.messageAttr.";
   private static final String SQS_MESSAGE_ATTRIBUTE_MD5_ATTRIBUTE = "sqs.messageAttrMd5";
   private final AmazonSQSAsync sqsAsync;
   private final PushSource.Context context;
   private final Map queueUrlToNamePrefix;
   private final int numMessagesPerRequest;
   private final long maxBatchWaitTimeMs;
   private final int maxBatchSize;
   private final String awsRegionLabel;
   private final SqsAttributesOption sqsAttributesOption;
   private final ErrorRecordHandler errorRecordHandler;
   private final int pollWaitTimeSeconds;
   private final Set messageAttributeNames;
   private final Multimap commitQueueUrlsToMessages = HashMultimap.create();
   private BatchContext batchContext;
   private long lastBatchStartTimestamp;
   private int batchRecordCount;

   SqsConsumerWorkerCallable(AmazonSQSAsync sqsAsync, PushSource.Context context, Map queueUrlToNamePrefix, int numMessagesPerRequest, long maxBatchWaitTimeMs, int maxBatchSize, String awsRegionLabel, SqsAttributesOption sqsAttributesOption, ErrorRecordHandler errorRecordHandler, int pollWaitTimeSeconds, Collection messageAttributeNames) {
      Utils.checkState(!queueUrlToNamePrefix.isEmpty(), "queueUrlToNamePrefix must be non-empty");
      this.sqsAsync = sqsAsync;
      this.context = context;
      this.queueUrlToNamePrefix = new HashMap();
      Optional var10000 = Optional.of(queueUrlToNamePrefix);
      Map var10001 = this.queueUrlToNamePrefix;
      Objects.requireNonNull(var10001);
      var10000.ifPresent(var10001::putAll);
      this.numMessagesPerRequest = numMessagesPerRequest;
      this.maxBatchWaitTimeMs = maxBatchWaitTimeMs;
      this.maxBatchSize = maxBatchSize;
      this.awsRegionLabel = awsRegionLabel;
      this.sqsAttributesOption = sqsAttributesOption;
      this.errorRecordHandler = errorRecordHandler;
      this.pollWaitTimeSeconds = pollWaitTimeSeconds;
      this.messageAttributeNames = new HashSet();
      if (messageAttributeNames != null) {
         this.messageAttributeNames.addAll(messageAttributeNames);
      }

   }

   public Exception call() throws Exception {
      Exception terminatingException = null;
      AmazonSQSAsync asyncConsumer = this.sqsAsync;
      ArrayBlockingQueue urlQueue = new ArrayBlockingQueue(this.queueUrlToNamePrefix.size(), false, this.queueUrlToNamePrefix.keySet());

      while(!this.context.isStopped() && terminatingException == null) {
         String nextQueueUrl = null;

         try {
            nextQueueUrl = (String)urlQueue.take();
            ReceiveMessageRequest receiveRequest = (new ReceiveMessageRequest()).withMaxNumberOfMessages(this.numMessagesPerRequest).withQueueUrl(nextQueueUrl);
            if (this.pollWaitTimeSeconds > 0) {
               receiveRequest.setWaitTimeSeconds(this.pollWaitTimeSeconds);
            }

            if (!this.messageAttributeNames.isEmpty()) {
               receiveRequest.setMessageAttributeNames(this.messageAttributeNames);
            }

            Future resultFuture = asyncConsumer.receiveMessageAsync(receiveRequest);
            ReceiveMessageResult result = (ReceiveMessageResult)resultFuture.get();
            Iterator var8 = result.getMessages().iterator();

            while(var8.hasNext()) {
               Message message = (Message)var8.next();
               String recordId = this.getRecordId(message, nextQueueUrl);
               DataParser parser = null;

               try {
                  parser = ((DataFormatParserService)this.context.getService(DataFormatParserService.class)).getParser(recordId, message.getBody());
                  Record record = null;

                  do {
                     String errorInformation;
                     try {
                        record = parser.parse();
                     } catch (RecoverableDataParserException var29) {
                        errorInformation = ErrorInformationRetriever.retrieveErrorCause(var29);
                        LOG.error(ErrorLogFormatter.formatException(Errors.SQS_04, var29, new Object[]{errorInformation}));
                        terminatingException = new StageException(Errors.SQS_04, new Object[]{errorInformation, var29});
                     } catch (DataParserException var30) {
                        errorInformation = ErrorInformationRetriever.retrieveErrorCause(var30);
                        LOG.error(ErrorLogFormatter.formatException(Errors.SQS_07, var30, new Object[]{errorInformation}));
                        this.errorRecordHandler.onError(Errors.SQS_07, new Object[]{errorInformation, var30});
                        break;
                     }
                  } while(record == null);

                  this.setSqsAttributesOnRecord(message, record, nextQueueUrl, (String)this.queueUrlToNamePrefix.get(nextQueueUrl));
                  this.startBatchIfNeeded();
                  this.batchContext.getBatchMaker().addRecord(record, new String[0]);
                  this.commitQueueUrlsToMessages.put(nextQueueUrl, message);
                  if (++this.batchRecordCount >= this.maxBatchSize) {
                     this.cycleBatch();
                  }
               } catch (DataParserException var31) {
                  String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var31);
                  LOG.error(ErrorLogFormatter.formatException(Errors.SQS_05, var31, new Object[]{errorInformation}));
                  terminatingException = new StageException(Errors.SQS_05, new Object[]{errorInformation, var31});
                  break;
               } finally {
                  if (parser != null) {
                     parser.close();
                  }

               }
            }

            boolean batchMaxTimeElapsed = Clock.systemUTC().millis() > this.lastBatchStartTimestamp + this.maxBatchWaitTimeMs;
            if (batchMaxTimeElapsed) {
               this.cycleBatch();
            }
         } catch (InterruptedException var33) {
            LOG.error("InterruptedException trying to get SQS messages: {}", var33.getMessage(), var33);
            Thread.currentThread().interrupt();
            break;
         } finally {
            if (nextQueueUrl != null) {
               urlQueue.put(nextQueueUrl);
            }

         }
      }

      this.flushBatch();
      Optional.ofNullable(asyncConsumer).ifPresent(AmazonSQS::shutdown);
      return terminatingException;
   }

   private void setSqsAttributesOnRecord(Message message, Record record, String queueUrl, String queueNamePrefix) {
      Record.Header header = record.getHeader();
      switch (this.sqsAttributesOption) {
         case ALL:
            header.setAttribute("sqs.queueUrl", queueUrl);
            Optional.of(message.getMessageAttributes()).ifPresent((attrs) -> {
               attrs.forEach((name, val) -> {
                  String stringValue = val.getStringValue();
                  if (stringValue != null) {
                     header.setAttribute("sqs.messageAttr." + name, stringValue);
                  }

               });
            });
            String body = message.getBody();
            if (body != null) {
               header.setAttribute("sqs.body", body);
            }

            String bodyMd5 = message.getMD5OfBody();
            if (bodyMd5 != null) {
               header.setAttribute("sqs.bodyMd5", bodyMd5);
            }

            String attrsMd5 = message.getMD5OfMessageAttributes();
            if (attrsMd5 != null) {
               header.setAttribute("sqs.messageAttrMd5", attrsMd5);
            }
         case BASIC:
            header.setAttribute("sqs.messageId", message.getMessageId());
            header.setAttribute("sqs.queueNamePrefix", queueNamePrefix);
            header.setAttribute("sqs.region", this.awsRegionLabel);
         case NONE:
         default:
      }
   }

   private void cycleBatch() {
      this.batchFlushHelper(true);
   }

   private void flushBatch() {
      this.batchFlushHelper(false);
   }

   private void batchFlushHelper(boolean startNew) {
      if (this.batchContext != null) {
         if (!this.context.isPreview() && this.context.getDeliveryGuarantee() == DeliveryGuarantee.AT_MOST_ONCE) {
            this.commitMessages();
         }

         boolean batchSuccessful = this.context.processBatch(this.batchContext);
         if (!this.context.isPreview() && batchSuccessful && this.context.getDeliveryGuarantee() == DeliveryGuarantee.AT_LEAST_ONCE) {
            this.commitMessages();
         }
      }

      this.batchRecordCount = 0;
      if (startNew && !this.context.isStopped()) {
         this.batchContext = this.context.startBatch();
         this.lastBatchStartTimestamp = Clock.systemUTC().millis();
      }

   }

   private void commitMessages() {
      Iterator var1 = this.commitQueueUrlsToMessages.keySet().iterator();

      while(var1.hasNext()) {
         String queueUrl = (String)var1.next();

         try {
            Map deleteRequestEntries = new HashMap();
            Iterator var4 = this.commitQueueUrlsToMessages.get(queueUrl).iterator();

            while(var4.hasNext()) {
               Message message = (Message)var4.next();
               deleteRequestEntries.put(message.getMessageId(), (new DeleteMessageBatchRequestEntry()).withReceiptHandle(message.getReceiptHandle()).withId(message.getMessageId()));
               if (deleteRequestEntries.size() >= this.numMessagesPerRequest) {
                  this.sendDeleteMessageBatchRequest(queueUrl, deleteRequestEntries.values());
                  deleteRequestEntries.clear();
               }
            }

            if (!deleteRequestEntries.isEmpty()) {
               this.sendDeleteMessageBatchRequest(queueUrl, deleteRequestEntries.values());
            }
         } catch (InterruptedException var6) {
            LOG.error("InterruptedException trying to delete SQS messages with IDs {} in queue {}", new Object[]{this.getPendingDeleteMessageIds(queueUrl), queueUrl, var6});
            Thread.currentThread().interrupt();
            break;
         }
      }

      this.commitQueueUrlsToMessages.clear();
   }

   private void sendDeleteMessageBatchRequest(String queueUrl, Collection deleteRequestEntries) throws InterruptedException {
      DeleteMessageBatchRequest deleteRequest = (new DeleteMessageBatchRequest()).withQueueUrl(queueUrl).withEntries(deleteRequestEntries);
      Future deleteResultFuture = this.sqsAsync.deleteMessageBatchAsync(deleteRequest);

      try {
         DeleteMessageBatchResult deleteResult = (DeleteMessageBatchResult)deleteResultFuture.get();
         if (deleteResult.getFailed() != null) {
            deleteResult.getFailed().forEach((failed) -> {
               LOG.error("Failed to delete message ID {} from queue {} with code {}, sender fault {}", new Object[]{failed.getId(), queueUrl, failed.getCode(), failed.getSenderFault()});
            });
         }

         if (LOG.isDebugEnabled() && deleteResult.getSuccessful() != null) {
            deleteResult.getSuccessful().forEach((success) -> {
               LOG.debug("Successfully deleted message ID {} from queue {}", success.getId(), queueUrl);
            });
         }

      } catch (ExecutionException var8) {
         String messageIds = this.getPendingDeleteMessageIds(queueUrl);
         String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var8);
         LOG.error(ErrorLogFormatter.formatException(Errors.SQS_08, var8, new Object[]{messageIds, queueUrl, errorInformation}));
         throw new StageException(Errors.SQS_08, new Object[]{messageIds, queueUrl, errorInformation, var8});
      }
   }

   private String getPendingDeleteMessageIds(String queueUrl) {
      StringBuilder messageIds = new StringBuilder();
      this.commitQueueUrlsToMessages.get(queueUrl).forEach((message) -> {
         if (messageIds.length() > 0) {
            messageIds.append(",");
         }

         messageIds.append(message.getMessageId());
      });
      return messageIds.toString();
   }

   private void startBatchIfNeeded() {
      if (this.batchContext == null) {
         this.cycleBatch();
      }

   }

   private String getRecordId(Message message, String queueUrl) {
      return String.format("SqsConsumer::%s::%s::%s", this.awsRegionLabel, queueUrl, message.getMessageId());
   }
}

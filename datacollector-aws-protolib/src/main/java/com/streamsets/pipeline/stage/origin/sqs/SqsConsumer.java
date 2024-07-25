package com.streamsets.pipeline.stage.origin.sqs;

import com.amazonaws.ClientConfiguration;
import com.amazonaws.auth.AWSCredentialsProvider;
import com.amazonaws.client.builder.AwsClientBuilder;
import com.amazonaws.regions.Regions;
import com.amazonaws.services.sqs.AmazonSQS;
import com.amazonaws.services.sqs.AmazonSQSAsync;
import com.amazonaws.services.sqs.AmazonSQSAsyncClientBuilder;
import com.amazonaws.services.sqs.AmazonSQSClientBuilder;
import com.amazonaws.services.sqs.model.AmazonSQSException;
import com.amazonaws.services.sqs.model.ListQueuesRequest;
import com.amazonaws.services.sqs.model.ListQueuesResult;
import com.google.common.base.Throwables;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.ToErrorContext;
import com.streamsets.pipeline.api.base.BasePushSource;
import com.streamsets.pipeline.lib.executor.SafeScheduledExecutorService;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.lib.aws.AWSUtil;
import com.streamsets.pipeline.stage.lib.aws.AwsRegion;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorCompletionService;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.SynchronousQueue;
import java.util.concurrent.TimeUnit;
import java.util.regex.PatternSyntaxException;
import java.util.stream.IntStream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SqsConsumer extends BasePushSource {
   private static final Logger LOG = LoggerFactory.getLogger(SqsConsumer.class);
   private static final String SQS_CONFIG_PREFIX = "sqsConfig.";
   private static final String SQS_THREAD_PREFIX = "SQS Consumer Worker - ";
   private final SqsConsumerConfigBean conf;
   private final BlockingQueue error = new SynchronousQueue();
   private ExecutorService executorService;
   private Regions region;
   private ClientConfiguration clientConfiguration;
   private AWSCredentialsProvider credentials;
   private final Map queueUrlToPrefix = new HashMap();

   public SqsConsumer(SqsConsumerConfigBean conf) {
      this.conf = conf;
   }

   protected List init() {
      List issues = super.init();
      if (this.conf.connection.region == AwsRegion.OTHER && (this.conf.connection.endpoint == null || this.conf.connection.endpoint.isEmpty())) {
         issues.add(((PushSource.Context)this.getContext()).createConfigIssue(Groups.SQS.name(), "sqsConfig.endpoint", Errors.SQS_01, new Object[0]));
         return issues;
      } else {
         try {
            this.clientConfiguration = AWSUtil.getClientConfiguration(this.conf.connection.proxyConfig);
         } catch (StageException var8) {
            issues.add(((PushSource.Context)this.getContext()).createConfigIssue(Groups.SQS.name(), "sqsConfig.proxyConfig", Errors.SQS_10, new Object[]{var8.getMessage(), var8}));
            return issues;
         }

         AmazonSQSClientBuilder builder = (AmazonSQSClientBuilder)AmazonSQSClientBuilder.standard().withClientConfiguration(this.clientConfiguration);
         this.region = AWSUtil.getRegion(this.conf.connection.region, this.conf.connection.endpoint);
         if (this.region == null) {
            builder.withEndpointConfiguration(new AwsClientBuilder.EndpointConfiguration(this.conf.connection.endpoint, null));
         } else {
            builder.withRegion(this.region);
         }

         try {
            this.credentials = AWSUtil.getCredentialsProvider(this.conf.connection.awsConfig, this.conf.connection.proxyConfig, this.getContext(), this.region, this.conf.connection.endpoint);
         } catch (StageException var7) {
            issues.add(((PushSource.Context)this.getContext()).createConfigIssue(Groups.SQS.name(), "sqsConfig.awsConfig", Errors.SQS_11, new Object[]{var7.getMessage(), var7}));
            return issues;
         }

         if (this.conf.specifyQueueURL) {
            this.conf.queueUrls.forEach((url) -> {
               this.queueUrlToPrefix.put(url, url);
            });
         } else {
            AmazonSQS validationClient = (AmazonSQS)((AmazonSQSClientBuilder)builder.withCredentials(this.credentials)).build();

            for(int i = 0; i < this.conf.queuePrefixes.size(); ++i) {
               String queueNamePrefix = (String)this.conf.queuePrefixes.get(i);
               ListQueuesResult result = validationClient.listQueues(new ListQueuesRequest(queueNamePrefix));
               if (LOG.isDebugEnabled()) {
                  LOG.debug("ListQueuesResult for prefix {}: {}", queueNamePrefix, result);
               }

               if (result.getQueueUrls().isEmpty()) {
                  issues.add(((PushSource.Context)this.getContext()).createConfigIssue(Groups.SQS.name(), "sqsConfig.queuePrefixes", Errors.SQS_02, new Object[]{queueNamePrefix}));
               }

               result.getQueueUrls().forEach((url) -> {
                  this.queueUrlToPrefix.put(url, queueNamePrefix);
               });
            }
         }

         if (this.queueUrlToPrefix.isEmpty()) {
            issues.add(((PushSource.Context)this.getContext()).createConfigIssue(Groups.SQS.name(), "sqsConfig.queuePrefixes", Errors.SQS_09, new Object[0]));
         }

         return issues;
      }
   }

   private AmazonSQSAsync buildAsyncClient() {
      AmazonSQSAsyncClientBuilder builder = AmazonSQSAsyncClientBuilder.standard();
      this.region = AWSUtil.getRegion(this.conf.connection.region, this.conf.connection.endpoint);
      if (this.region == null) {
         builder.withEndpointConfiguration(new AwsClientBuilder.EndpointConfiguration(this.conf.connection.endpoint, null));
      } else {
         builder.withRegion(this.region);
      }

      builder.setCredentials(this.credentials);
      builder.setClientConfiguration(this.clientConfiguration);
      return (AmazonSQSAsync)builder.build();
   }

   public void destroy() {
      Optional.ofNullable(this.executorService).ifPresent(ExecutorService::shutdownNow);
      super.destroy();
   }

   public int getNumberOfThreads() {
      return this.conf.numThreads;
   }

   public void produce(Map lastOffsets, int maxBatchSize) {
      try {
         int batchSize = Math.min(this.conf.maxBatchSize, maxBatchSize);
         if (!((PushSource.Context)this.getContext()).isPreview() && this.conf.maxBatchSize > maxBatchSize) {
            ((PushSource.Context)this.getContext()).reportError(Errors.SQS_12, new Object[]{maxBatchSize});
         }

         int numThreads = this.getNumberOfThreads();
         this.executorService = new SafeScheduledExecutorService(numThreads, "SQS Consumer Worker - ");
         ExecutorCompletionService completionService = new ExecutorCompletionService(this.executorService);
         IntStream.range(0, numThreads).forEach((threadNumber) -> {
            List threadQueueUrls = getQueueUrlsForThread(new ArrayList(this.queueUrlToPrefix.keySet()), threadNumber, numThreads);
            Map threadQueueUrlsToNames = new HashMap();
            threadQueueUrls.forEach((url) -> {
               threadQueueUrlsToNames.put(url, (String)this.queueUrlToPrefix.get(url));
            });
            if (threadQueueUrlsToNames.isEmpty()) {
               if (LOG.isWarnEnabled()) {
                  LOG.warn("No queues available for thread {}, so it will not be run", threadNumber);
               }
            } else {
               SqsConsumerWorkerCallable workerCallable = new SqsConsumerWorkerCallable(this.buildAsyncClient(), (PushSource.Context)this.getContext(), threadQueueUrlsToNames, this.conf.numberOfMessagesPerRequest, this.conf.maxBatchTimeMs, batchSize, this.region.getName(), this.conf.sqsAttributesOption, new DefaultErrorRecordHandler(this.getContext(), (ToErrorContext)this.getContext()), this.conf.pollWaitTimeSeconds, this.conf.sqsMessageAttributeNames);
               completionService.submit(workerCallable);
            }

         });

         while(!((PushSource.Context)this.getContext()).isStopped()) {
            this.checkWorkerStatus(completionService);
         }
      } finally {
         this.shutdownExecutorIfNeeded();
      }

      try {
         ((Optional)CompletableFuture.supplyAsync(() -> {
            while(!((PushSource.Context)this.getContext()).isStopped()) {
               try {
                  Throwable t = (Throwable)this.error.poll(100L, TimeUnit.MILLISECONDS);
                  if (t != null) {
                     return Optional.of(t);
                  }
               } catch (InterruptedException var2) {
                  Thread.currentThread().interrupt();
               }
            }

            return Optional.empty();
         }).get()).ifPresent((t) -> {
            throw Throwables.propagate(t);
         });
      } catch (ExecutionException | InterruptedException var9) {
         throw Throwables.propagate(var9);
      }
   }

   private static List getQueueUrlsForThread(List allUrls, int threadNumber, int maxThreads) {
      List urls = new LinkedList();
      IntStream.range(0, allUrls.size()).filter((i) -> {
         return i % maxThreads == threadNumber;
      }).forEach((i) -> {
         urls.add((String)allUrls.get(i));
      });
      return urls;
   }

   private void checkWorkerStatus(ExecutorCompletionService completionService) {
      Future future = completionService.poll();
      if (future != null) {
         try {
            Exception terminatingException = (Exception)future.get();
            if (terminatingException != null) {
               if (terminatingException instanceof StageException) {
                  throw (StageException)terminatingException;
               }

               throw new StageException(Errors.SQS_06, new Object[]{terminatingException.getMessage(), terminatingException});
            }
         } catch (InterruptedException var6) {
            LOG.error("Thread interrupted", var6);
            Thread.currentThread().interrupt();
         } catch (ExecutionException var7) {
            Throwable cause = Throwables.getRootCause(var7);
            if (cause instanceof StageException) {
               throw (StageException)cause;
            }

            if (cause instanceof AmazonSQSException) {
               AmazonSQSException exception = (AmazonSQSException)cause;
               LOG.debug("Error while reading from SQS: %s", cause);
               throw new StageException(Errors.SQS_13, new Object[]{getQueueName(exception.getLocalizedMessage()), exception.getErrorCode()});
            }

            LOG.error("ExecutionException attempting to get completion service result: {}", var7.getMessage(), var7);
            throw new StageException(Errors.SQS_03, new Object[]{var7.toString(), var7});
         }
      }

   }

   private static String getQueueName(String localizedMessage) {
      try {
         return localizedMessage.split("arn:aws:sqs:")[1].split(" ")[0];
      } catch (ArrayIndexOutOfBoundsException | PatternSyntaxException var2) {
         LOG.error("Cannot extract queue name from error message '{}':", localizedMessage, var2);
         return "Unknown";
      }
   }

   private void shutdownExecutorIfNeeded() {
      Optional.ofNullable(this.executorService).ifPresent((executor) -> {
         if (!executor.isTerminated()) {
            LOG.info("Shutting down executor service");
            executor.shutdown();
         }

      });
   }
}

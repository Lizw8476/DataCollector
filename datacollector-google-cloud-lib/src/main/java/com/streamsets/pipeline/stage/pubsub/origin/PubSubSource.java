package com.streamsets.pipeline.stage.pubsub.origin;

import com.google.api.core.AbstractApiService;
import com.google.api.core.ApiService;
import com.google.api.gax.batching.FlowControlSettings;
import com.google.api.gax.batching.FlowController.LimitExceededBehavior;
import com.google.api.gax.core.CredentialsProvider;
import com.google.api.gax.core.ExecutorProvider;
import com.google.api.gax.core.InstantiatingExecutorProvider;
import com.google.api.gax.grpc.InstantiatingGrpcChannelProvider;
import com.google.cloud.pubsub.v1.Subscriber;
import com.google.cloud.pubsub.v1.SubscriptionAdminClient;
import com.google.cloud.pubsub.v1.SubscriptionAdminSettings;
import com.google.cloud.pubsub.v1.TopicAdminClient;
import com.google.cloud.pubsub.v1.TopicAdminSettings;
import com.google.common.base.Strings;
import com.google.common.base.Throwables;
import com.google.common.util.concurrent.MoreExecutors;
import com.google.iam.v1.TestIamPermissionsResponse;
import com.google.pubsub.v1.ListSubscriptionsRequest;
import com.google.pubsub.v1.ProjectSubscriptionName;
import com.google.pubsub.v1.Subscription;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.BasePushSource;
import com.streamsets.pipeline.lib.parser.DataParserFactory;
import com.streamsets.pipeline.lib.util.ThreadUtil;
import com.streamsets.pipeline.stage.pubsub.lib.Errors;
import com.streamsets.pipeline.stage.pubsub.lib.Groups;
import com.streamsets.pipeline.stage.pubsub.lib.MessageProcessor;
import com.streamsets.pipeline.stage.pubsub.lib.MessageProcessorImpl;
import com.streamsets.pipeline.stage.pubsub.lib.MessageReceiverImpl;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.SynchronousQueue;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PubSubSource extends BasePushSource {
   private static final Logger LOG = LoggerFactory.getLogger(PubSubSource.class);
   private static final String PUBSUB_SUBSCRIPTIONS_GET_PERMISSION = "pubsub.subscriptions.get";
   private static final int MAX_INBOUND_MESSAGE_SIZE = 20971520;
   private final PubSubSourceConfig conf;
   private CredentialsProvider credentialsProvider;
   private List<Subscriber> subscribers = new ArrayList();
   private List<MessageProcessor> messageProcessors = new ArrayList();
   private DataParserFactory parserFactory;
   private ExecutorService executor = null;

   PubSubSource(PubSubSourceConfig conf) {
      this.conf = conf;
   }

   public void destroy() {
      if (this.parserFactory != null) {
         this.parserFactory.destroy();
      }

      try {
         LOG.debug("Stopping subscribers");
         this.subscribers.forEach(AbstractApiService::stopAsync);
         this.subscribers.forEach(AbstractApiService::awaitTerminated);
         LOG.debug("Stopping message processors");
         this.messageProcessors.forEach(MessageProcessor::stop);
      } finally {
         LOG.info("Stopped {} processing threads", this.conf.maxThreads);
         this.subscribers.clear();
         this.messageProcessors.clear();
      }

      if (this.executor != null) {
         LOG.debug("Shutting down executor service");
         this.executor.shutdown();

         try {
            this.executor.awaitTermination(Long.MAX_VALUE, TimeUnit.NANOSECONDS);
         } catch (InterruptedException var9) {
            LOG.warn("Orderly shutdown interrupted.");
         } finally {
            Thread.currentThread().interrupt();
         }

      }
   }

   protected List init() {
      List<ConfigIssue> issues = super.init();
      this.conf.dataFormatConfig.stringBuilderPoolSize = this.getNumberOfThreads();
      boolean init = this.conf.dataFormatConfig.init(this.getContext(), this.conf.dataFormat, Groups.PUBSUB.name(), "conf.dataFormat.", issues);
      if (init) {
         this.parserFactory = this.conf.dataFormatConfig.getParserFactory();
      }

      this.conf.credentials.getCredentialsProvider(this.getContext(), issues).ifPresent((p) -> {
         this.credentialsProvider = p;
      });
      if (issues.isEmpty()) {
         issues.addAll(this.testPermissions(this.conf));
      }

      return issues;
   }

   private List testPermissions(PubSubSourceConfig conf) {
      List<ConfigIssue> issues = new ArrayList();

      TopicAdminSettings settings;
      try {
         settings = ((TopicAdminSettings.Builder)TopicAdminSettings.newBuilder().setCredentialsProvider(this.credentialsProvider)).build();
      } catch (IOException var14) {
         LOG.error(Errors.PUBSUB_04.getMessage(), var14.toString(), var14);
         issues.add(((PushSource.Context)this.getContext()).createConfigIssue(Groups.CREDENTIALS.name(), "conf.credentials.connection.credentialsProvider", Errors.PUBSUB_04, new Object[]{var14.toString()}));
         return issues;
      }

      try {
         TopicAdminClient topicAdminClient = TopicAdminClient.create(settings);

         label105: {
            label106: {
               try {
                  label107: {
                     SubscriptionAdminSettings subAdminSettings;
                     try {
                        subAdminSettings = ((SubscriptionAdminSettings.Builder)SubscriptionAdminSettings.newBuilder().setCredentialsProvider(this.credentialsProvider)).build();
                     } catch (IOException var15) {
                        LOG.error(Errors.PUBSUB_04.getMessage(), var15.toString(), var15);
                        issues.add(((PushSource.Context)this.getContext()).createConfigIssue(Groups.CREDENTIALS.name(), "conf.credentials.connection.credentialsProvider", Errors.PUBSUB_04, new Object[]{var15.toString()}));
                        break label107;
                     }

                     try {
                        SubscriptionAdminClient subscriptionAdminClient = SubscriptionAdminClient.create(subAdminSettings);

                        try {
                           ListSubscriptionsRequest listSubscriptionsRequest = ListSubscriptionsRequest.newBuilder().setProject("projects/" + conf.credentials.getProjectId()).build();
                           SubscriptionAdminClient.ListSubscriptionsPagedResponse response = subscriptionAdminClient.listSubscriptions(listSubscriptionsRequest);
                           Iterable subscriptions = response.iterateAll();
                           Iterator var10 = subscriptions.iterator();

                           while(var10.hasNext()) {
                              Subscription subscription = (Subscription)var10.next();
                              LOG.info("Subscription '{}' exists for topic '{}'", subscription.getName(), subscription.getTopic());
                           }
                        } catch (Throwable var16) {
                           if (subscriptionAdminClient != null) {
                              try {
                                 subscriptionAdminClient.close();
                              } catch (Throwable var13) {
                                 var16.addSuppressed(var13);
                              }
                           }

                           throw var16;
                        }

                        if (subscriptionAdminClient != null) {
                           subscriptionAdminClient.close();
                        }
                     } catch (IOException var17) {
                        LOG.error(Errors.PUBSUB_04.getMessage(), var17.toString(), var17);
                        issues.add(((PushSource.Context)this.getContext()).createConfigIssue(Groups.CREDENTIALS.name(), "conf.credentials.connection.credentialsProvider", Errors.PUBSUB_04, new Object[]{var17.toString()}));
                        break label106;
                     }

                     List permissions = new LinkedList();
                     permissions.add("pubsub.subscriptions.get");
                     ProjectSubscriptionName subscriptionName = ProjectSubscriptionName.of(conf.credentials.getProjectId(), conf.subscriptionId);
                     TestIamPermissionsResponse testedPermissions = topicAdminClient.testIamPermissions(subscriptionName.toString(), permissions);
                     if (testedPermissions.getPermissionsCount() != 1) {
                        issues.add(((PushSource.Context)this.getContext()).createConfigIssue(Groups.CREDENTIALS.name(), "conf.credentials.connection.credentialsProvider", Errors.PUBSUB_03, new Object[0]));
                     }
                     break label105;
                  }
               } catch (Throwable var18) {
                  if (topicAdminClient != null) {
                     try {
                        topicAdminClient.close();
                     } catch (Throwable var12) {
                        var18.addSuppressed(var12);
                     }
                  }

                  throw var18;
               }

               if (topicAdminClient != null) {
                  topicAdminClient.close();
               }

               return issues;
            }

            if (topicAdminClient != null) {
               topicAdminClient.close();
            }

            return issues;
         }

         if (topicAdminClient != null) {
            topicAdminClient.close();
         }
      } catch (Exception var19) {
         LOG.error(Errors.PUBSUB_04.getMessage(), var19.toString(), var19);
         issues.add(((PushSource.Context)this.getContext()).createConfigIssue(Groups.CREDENTIALS.name(), "conf.credentials.connection.credentialsProvider", Errors.PUBSUB_04, new Object[]{var19.toString()}));
      }

      return issues;
   }

   public int getNumberOfThreads() {
      return this.conf.maxThreads;
   }

   public void produce(Map lastOffsets, int maxBatchSize) throws StageException {
      SynchronousQueue workQueue = new SynchronousQueue();
      ProjectSubscriptionName subscriptionName = ProjectSubscriptionName.of(this.conf.credentials.getProjectId(), this.conf.subscriptionId);
      this.executor = Executors.newFixedThreadPool(this.getNumberOfThreads());
      int batchSize = Math.min(maxBatchSize, this.conf.basic.maxBatchSize);
      if (!((PushSource.Context)this.getContext()).isPreview() && this.conf.basic.maxBatchSize > maxBatchSize) {
         ((PushSource.Context)this.getContext()).reportError(Errors.PUBSUB_10, new Object[]{maxBatchSize});
      }

      for(int i = 0; i < this.conf.maxThreads; ++i) {
         MessageProcessor messageProcessor = new MessageProcessorImpl((PushSource.Context)this.getContext(), batchSize, (long)this.conf.basic.maxWaitTime, this.parserFactory, workQueue);
         this.executor.submit(messageProcessor);
         this.messageProcessors.add(messageProcessor);
      }

      ExecutorProvider executorProvider = InstantiatingExecutorProvider.newBuilder().setExecutorThreadCount(this.conf.advanced.numThreadsPerSubscriber).build();
      InstantiatingGrpcChannelProvider channelProvider = this.getChannelProvider();
      FlowControlSettings flowControlSettings = this.getFlowControlSettings();

      for(int i = 0; i < this.conf.advanced.numSubscribers; ++i) {
         Subscriber s = Subscriber.newBuilder(subscriptionName, new MessageReceiverImpl(workQueue)).setCredentialsProvider(this.credentialsProvider).setExecutorProvider(executorProvider).setChannelProvider(channelProvider).setFlowControlSettings(flowControlSettings).build();
         s.addListener(new ApiService.Listener() {
            public void failed(ApiService.State from, Throwable failure) {
               PubSubSource.LOG.error("Exception thrown in Subscriber: {}", failure.toString(), failure);
               PubSubSource.LOG.error("Subscriber state: {}", from.toString());
               Throwables.propagate(failure);
            }
         }, MoreExecutors.directExecutor());
         this.subscribers.add(s);
      }

      try {
         this.subscribers.forEach(Subscriber::startAsync);
      } finally {
         LOG.info("Started {} subscribers.", this.conf.maxThreads);
      }

      while(!((PushSource.Context)this.getContext()).isStopped()) {
         ThreadUtil.sleep(1000L);
      }

   }

   private FlowControlSettings getFlowControlSettings() {
      return FlowControlSettings.newBuilder().setLimitExceededBehavior(LimitExceededBehavior.Block).setMaxOutstandingElementCount((long)this.conf.basic.maxBatchSize * (long)this.conf.maxThreads / (long)this.conf.advanced.numSubscribers).build();
   }

   private InstantiatingGrpcChannelProvider getChannelProvider() {
      return SubscriptionAdminSettings.defaultGrpcTransportProviderBuilder().setMaxInboundMessageSize(20971520).setEndpoint(Strings.isNullOrEmpty(this.conf.advanced.customEndpoint) ? SubscriptionAdminSettings.getDefaultEndpoint() : this.conf.advanced.customEndpoint).build();
   }
}

package com.streamsets.pipeline.stage.origin.redis;

import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageException;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import redis.clients.jedis.JedisPubSub;

public class RedisSubscriptionSource extends BaseRedisSource {
   private final List subscriptionChannels;
   private final List subscriptionPatterns;
   private ConcurrentLinkedQueue buffer = new ConcurrentLinkedQueue();
   private Thread subscribeThread;
   private Thread psubscribeThread;
   private RedisListener redisListener;
   private boolean checkBatchSize = true;

   public RedisSubscriptionSource(RedisOriginConfigBean redisOriginConfigBean) {
      super(redisOriginConfigBean);
      this.subscriptionChannels = redisOriginConfigBean.subscriptionChannels;
      this.subscriptionPatterns = redisOriginConfigBean.subscriptionPatterns;
   }

   protected List init() {
      List issues = super.init();
      if (this.subscriptionChannels.size() > 0 || this.subscriptionPatterns.size() > 0) {
         int i;
         if (this.subscriptionChannels.size() > 0) {
            for(i = 0; i < this.subscriptionChannels.size(); ++i) {
               if (((String)this.subscriptionChannels.get(i)).isEmpty()) {
                  this.subscriptionChannels.remove(i);
                  --i;
               }
            }
         }

         if (this.subscriptionPatterns.size() > 0) {
            for(i = 0; i < this.subscriptionPatterns.size(); ++i) {
               if (((String)this.subscriptionPatterns.get(i)).isEmpty()) {
                  this.subscriptionPatterns.remove(i);
                  --i;
               }
            }
         }
      }

      if (this.createRedisClient(issues)) {
         if (this.subscriptionChannels.size() < 1 && this.subscriptionPatterns.size() < 1) {
            issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.REDIS.name(), this.subscriptionChannels.toString(), Errors.REDIS_04, new Object[]{this.conf.subscriptionChannels}));
         } else {
            this.checkSubscribe(issues);
         }
      }

      return issues;
   }

   public void destroy() {
      this.redisListener = null;
      super.destroy();
   }

   public String produce(String lastSourceOffset, int maxBatchSize, BatchMaker batchMaker) throws StageException {
      long nextSourceOffset = 0L;
      lastSourceOffset = lastSourceOffset == null ? "" : lastSourceOffset;
      if (!lastSourceOffset.equals("")) {
         nextSourceOffset = Long.parseLong(lastSourceOffset);
      }

      int recordCounter = 0;
      long startTime = System.currentTimeMillis();
      int maxRecords = Math.min(maxBatchSize, this.conf.maxBatchSize);
      if (!((Source.Context)this.getContext()).isPreview() && this.checkBatchSize && this.conf.maxBatchSize > maxBatchSize) {
         ((Source.Context)this.getContext()).reportError(Errors.REDIS_06, new Object[]{maxBatchSize});
         this.checkBatchSize = false;
      }

      while(recordCounter < maxRecords && startTime + (long)this.conf.maxWaitTime > System.currentTimeMillis()) {
         String message = (String)this.buffer.poll();
         if (null == message) {
            try {
               Thread.sleep(100L);
            } catch (Exception var14) {
               LOG.debug(var14.getMessage(), var14);
               break;
            }
         } else {
            List records = this.processRedisMessage("id::" + nextSourceOffset, message);
            Iterator var12 = records.iterator();

            while(var12.hasNext()) {
               Record record = (Record)var12.next();
               batchMaker.addRecord(record, new String[0]);
            }

            recordCounter += records.size();
            ++nextSourceOffset;
         }
      }

      return lastSourceOffset;
   }

   private boolean checkSubscribe(final List issues) {
      final AtomicBoolean isOk = new AtomicBoolean(false);
      this.redisListener = new RedisListener();
      Thread.UncaughtExceptionHandler eh = new Thread.UncaughtExceptionHandler() {
         public void uncaughtException(Thread t, Throwable e) {
            issues.add(((Source.Context)RedisSubscriptionSource.this.getContext()).createConfigIssue(Groups.REDIS.name(), "subscriptionChannels", Errors.REDIS_02, new Object[]{RedisSubscriptionSource.this.subscriptionChannels, e.toString()}));
            isOk.set(false);
         }
      };

      try {
         this.startChannelSubscriberThread(eh);
         this.startPatternSubscriberThread(eh);

         int i;
         for(i = 0; !isOk.get() && i < this.conf.connectionTimeout; ++i) {
            if (this.redisListener.isSubscribed()) {
               isOk.set(true);
               break;
            }

            Thread.sleep(1000L);
         }

         if (i == this.conf.connectionTimeout) {
            issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.REDIS.name(), "conf.connection.uri", Errors.REDIS_05, new Object[]{this.conf.connection.uri}));
         }
      } catch (Exception var5) {
         issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.REDIS.name(), "subscriptionChannels", Errors.REDIS_02, new Object[]{this.subscriptionChannels, var5.toString()}));
         LOG.debug(var5.getMessage(), var5);
         isOk.set(false);
      }

      return isOk.get();
   }

   private void startPatternSubscriberThread(Thread.UncaughtExceptionHandler eh) {
      if (null != this.subscriptionPatterns && !this.subscriptionPatterns.isEmpty()) {
         Runnable psubscribeRunnable = new Runnable() {
            public void run() {
               while(!Thread.currentThread().isInterrupted()) {
                  RedisSubscriptionSource.this.redisClient.psubscribe(RedisSubscriptionSource.this.redisListener, (String[])RedisSubscriptionSource.this.subscriptionPatterns.toArray(new String[RedisSubscriptionSource.this.subscriptionPatterns.size()]));
               }

            }
         };
         this.psubscribeThread = new Thread(psubscribeRunnable);
         this.psubscribeThread.setUncaughtExceptionHandler(eh);
         this.psubscribeThread.start();
      }

   }

   private void startChannelSubscriberThread(Thread.UncaughtExceptionHandler eh) {
      if (null != this.subscriptionChannels && !this.subscriptionChannels.isEmpty()) {
         Runnable subscribeRunnable = new Runnable() {
            public void run() {
               while(!Thread.currentThread().isInterrupted()) {
                  RedisSubscriptionSource.this.redisClient.subscribe(RedisSubscriptionSource.this.redisListener, (String[])RedisSubscriptionSource.this.subscriptionChannels.toArray(new String[RedisSubscriptionSource.this.subscriptionChannels.size()]));
               }

            }
         };
         this.subscribeThread = new Thread(subscribeRunnable);
         this.subscribeThread.setUncaughtExceptionHandler(eh);
         this.subscribeThread.start();
      }

   }

   class RedisListener extends JedisPubSub {
      public void onPMessage(String pattern, String channel, String message) {
         RedisSubscriptionSource.this.buffer.add(message);
         super.onPMessage(pattern, channel, message);
      }

      public void onMessage(String channel, String message) {
         RedisSubscriptionSource.this.buffer.add(message);
         super.onMessage(channel, message);
      }
   }
}

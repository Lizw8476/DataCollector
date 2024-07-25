package com.streamsets.pipeline.stage.origin.multikafka.loader;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.base.Preconditions;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.kafka.KafkaAutoOffsetReset;
import com.streamsets.pipeline.lib.kafka.TopicSubscriptionType;
import com.streamsets.pipeline.stage.origin.multikafka.MultiKafkaBeanConfig;
import com.streamsets.pipeline.stage.origin.multikafka.MultiSdcKafkaConsumer;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Properties;
import java.util.ServiceLoader;
import java.util.Set;
import org.apache.commons.lang.StringUtils;

public abstract class KafkaConsumerLoader {
   private static KafkaConsumerLoader delegate;
   private static KafkaConsumerLoader testDelegate;
   private static final String TEST_DELEGATE_NAME = "com.streamsets.pipeline.stage.origin.multikafka.loader.MockKafkaConsumerLoader";
   @VisibleForTesting
   public static boolean isTest = false;
   private static ServiceLoader kafkaConsumerServiceLoader = ServiceLoader.load(KafkaConsumerLoader.class);

   protected abstract void validateConsumerConfiguration(Properties var1, Stage.Context var2, KafkaAutoOffsetReset var3, long var4, TopicSubscriptionType var6, List var7, String var8);

   protected abstract MultiSdcKafkaConsumer createConsumerInternal(Properties var1);

   public static MultiSdcKafkaConsumer createConsumer(Properties properties, Stage.Context context, MultiKafkaBeanConfig config) {
      if (isTest) {
         Preconditions.checkNotNull(testDelegate);
         testDelegate.validateConsumerConfiguration(properties, context, config.kafkaAutoOffsetReset, config.timestampToSearchOffsets, config.topicSubscriptionType, config.topicList, config.topicPattern);
         return testDelegate.createConsumerInternal(properties);
      } else {
         Preconditions.checkNotNull(delegate);
         delegate.validateConsumerConfiguration(properties, context, config.kafkaAutoOffsetReset, config.timestampToSearchOffsets, config.topicSubscriptionType, config.topicList, config.topicPattern);
         return delegate.createConsumerInternal(properties);
      }
   }

   static {
      int count = 0;
      Set loaderClasses = new HashSet();
      Iterator var2 = kafkaConsumerServiceLoader.iterator();

      while(true) {
         while(var2.hasNext()) {
            KafkaConsumerLoader loader = (KafkaConsumerLoader)var2.next();
            String loaderName = loader.getClass().getName();
            if ("com.streamsets.pipeline.stage.origin.multikafka.loader.MockKafkaConsumerLoader".equals(loaderName)) {
               testDelegate = loader;
            } else if (delegate == null || delegate.getClass().isAssignableFrom(loader.getClass())) {
               if (delegate != null) {
                  loaderClasses.remove(delegate.getClass().getName());
                  --count;
               }

               delegate = loader;
               loaderClasses.add(loaderName);
               ++count;
            }
         }

         if (count > 1) {
            throw new RuntimeException(Utils.format("Unexpected number of loaders, found {} instead of 1: {}", new Object[]{count, StringUtils.join(loaderClasses, ", ")}));
         }

         return;
      }
   }
}

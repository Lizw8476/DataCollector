package com.streamsets.pipeline.kafka.api;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.collect.ImmutableMap;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.ServiceLoader;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;
import org.apache.commons.lang.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class FactoriesBean {
   private static final Logger LOG = LoggerFactory.getLogger(FactoriesBean.class);
   private static ServiceLoader factoriesBeanLoader = ServiceLoader.load(FactoriesBean.class);
   private static FactoriesBean factoriesBean;
   private static final Map classHierarchy = ImmutableMap.of("com.streamsets.pipeline.kafka.impl.Kafka09FactoriesBean", new String[]{"com.streamsets.pipeline.kafka.impl.Kafka10FactoriesBean", "com.streamsets.pipeline.kafka.impl.Kafka11FactoriesBean", "com.streamsets.pipeline.kafka.impl.MapR52Streams09FactoriesBean", "com.streamsets.pipeline.kafka.impl.MapR61Streams11FactoriesBean", "com.streamsets.pipeline.kafka.impl.MapR70Streams11FactoriesBean"}, "com.streamsets.pipeline.kafka.impl.Kafka11FactoriesBean", new String[]{"com.streamsets.pipeline.kafka.impl.Kafka1_0FactoriesBean", "com.streamsets.pipeline.kafka.impl.Kafka20FactoriesBean"}, "com.streamsets.pipeline.kafka.impl.Kafka1_0FactoriesBean", new String[]{"com.streamsets.pipeline.kafka.impl.Kafka20FactoriesBean"}, "com.streamsets.pipeline.kafka.impl.MapRStreams09FactoriesBean", new String[]{"com.streamsets.pipeline.kafka.impl.MapR52Streams09FactoriesBean"});

   public abstract SdcKafkaProducerFactory createSdcKafkaProducerFactory();

   public abstract SdcKafkaValidationUtilFactory createSdcKafkaValidationUtilFactory();

   public abstract SdcKafkaConsumerFactory createSdcKafkaConsumerFactory();

   public abstract SdcKafkaLowLevelConsumerFactory createSdcKafkaLowLevelConsumerFactory();

   private static boolean isSubclass(String bean, String superclass) {
      String[] subclasses = (String[])classHierarchy.get(superclass);
      if (subclasses == null) {
         return false;
      } else {
         String[] var3 = subclasses;
         int var4 = subclasses.length;

         for(int var5 = 0; var5 < var4; ++var5) {
            String subclass = var3[var5];
            if (subclass.equals(bean) || isSubclass(bean, subclass)) {
               return true;
            }
         }

         return false;
      }
   }

   @VisibleForTesting
   static FactoriesBean loadBean(List beans) {
      Set loadedBeans = new HashSet();
      FactoriesBean factoriesBean = null;
      Iterator var3 = beans.iterator();

      while(true) {
         String beanName;
         boolean subclass;
         do {
            if (!var3.hasNext()) {
               if (loadedBeans.size() > 1) {
                  throw new RuntimeException(Utils.format("Unexpected number of loaders, found {} instead of 1: {}", new Object[]{loadedBeans.size(), StringUtils.join(loadedBeans, ", ")}));
               }

               return factoriesBean;
            }

            FactoriesBean bean = (FactoriesBean)var3.next();
            beanName = bean.getClassName();
            LOG.info("Found FactoriesBean loader {}", beanName);
            subclass = false;
            if (factoriesBean == null || isSubclass(beanName, factoriesBean.getClassName())) {
               if (factoriesBean != null) {
                  loadedBeans.remove(factoriesBean.getClassName());
               }

               factoriesBean = bean;
               subclass = true;
            }
         } while(!subclass && isSubclass(factoriesBean.getClassName(), beanName));

         loadedBeans.add(beanName);
      }
   }

   public static SdcKafkaProducerFactory getKafkaProducerFactory() {
      return factoriesBean.createSdcKafkaProducerFactory();
   }

   public static SdcKafkaValidationUtilFactory getKafkaValidationUtilFactory() {
      return factoriesBean.createSdcKafkaValidationUtilFactory();
   }

   public static SdcKafkaConsumerFactory getKafkaConsumerFactory() {
      return factoriesBean.createSdcKafkaConsumerFactory();
   }

   public static SdcKafkaLowLevelConsumerFactory getKafkaLowLevelConsumerFactory() {
      return factoriesBean.createSdcKafkaLowLevelConsumerFactory();
   }

   public String getClassName() {
      return this.getClass().getName();
   }

   static {
      factoriesBean = loadBean((List)StreamSupport.stream(factoriesBeanLoader.spliterator(), false).collect(Collectors.toList()));
   }
}

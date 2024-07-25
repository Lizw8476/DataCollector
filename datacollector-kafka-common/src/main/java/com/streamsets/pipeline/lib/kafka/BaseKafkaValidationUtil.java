package com.streamsets.pipeline.lib.kafka;

import com.google.common.net.HostAndPort;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.kafka.api.KafkaDestinationGroups;
import com.streamsets.pipeline.kafka.api.SdcKafkaValidationUtil;
import java.util.ArrayList;
import java.util.List;
import org.apache.zookeeper.common.PathUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class BaseKafkaValidationUtil implements SdcKafkaValidationUtil {
   private static final Logger LOG = LoggerFactory.getLogger(BaseKafkaValidationUtil.class);

   public List validateKafkaBrokerConnectionString(List issues, String connectionString, String configGroupName, String configName, Stage.Context context) {
      List kafkaBrokers = new ArrayList();
      if (connectionString != null && !connectionString.isEmpty()) {
         String[] brokers = connectionString.split(",");
         String[] var8 = brokers;
         int var9 = brokers.length;

         for(int var10 = 0; var10 < var9; ++var10) {
            String broker = var8[var10];

            try {
               HostAndPort hostAndPort = HostAndPort.fromString(broker);
               if (hostAndPort.hasPort() && hostAndPort.getPort() >= 0) {
                  kafkaBrokers.add(hostAndPort);
               } else {
                  issues.add(context.createConfigIssue(configGroupName, configName, KafkaErrors.KAFKA_07, new Object[]{connectionString}));
               }
            } catch (IllegalArgumentException var13) {
               issues.add(context.createConfigIssue(configGroupName, configName, KafkaErrors.KAFKA_07, new Object[]{connectionString}));
            }
         }
      } else {
         issues.add(context.createConfigIssue(configGroupName, configName, KafkaErrors.KAFKA_06, new Object[]{configName}));
      }

      return kafkaBrokers;
   }

   public List validateZkConnectionString(List issues, String connectString, String configGroupName, String configName, Stage.Context context) {
      List kafkaBrokers = new ArrayList();
      if (connectString != null && !connectString.isEmpty()) {
         int off = connectString.indexOf(47);
         if (off >= 0) {
            String chrootPath = connectString.substring(off);
            if (chrootPath.length() > 1) {
               try {
                  PathUtils.validatePath(chrootPath);
               } catch (IllegalArgumentException var15) {
                  LOG.error(KafkaErrors.KAFKA_09.getMessage(), new Object[]{connectString, var15.toString(), var15});
                  issues.add(context.createConfigIssue(configGroupName, configName, KafkaErrors.KAFKA_09, new Object[]{connectString, var15.toString()}));
               }
            }

            connectString = connectString.substring(0, off);
         }

         String[] brokers = connectString.split(",");
         String[] var10 = brokers;
         int var11 = brokers.length;

         for(int var12 = 0; var12 < var11; ++var12) {
            String broker = var10[var12];

            try {
               HostAndPort hostAndPort = HostAndPort.fromString(broker);
               if (hostAndPort.hasPort() && hostAndPort.getPort() >= 0) {
                  kafkaBrokers.add(hostAndPort);
               } else {
                  issues.add(context.createConfigIssue(configGroupName, configName, KafkaErrors.KAFKA_09, new Object[]{connectString, "Valid port must be specified"}));
               }
            } catch (IllegalArgumentException var16) {
               LOG.error(KafkaErrors.KAFKA_09.getMessage(), new Object[]{connectString, var16.toString(), var16});
               issues.add(context.createConfigIssue(configGroupName, configName, KafkaErrors.KAFKA_09, new Object[]{connectString, var16.toString()}));
            }
         }

         return kafkaBrokers;
      } else {
         issues.add(context.createConfigIssue(configGroupName, configName, KafkaErrors.KAFKA_06, new Object[]{configName}));
         return kafkaBrokers;
      }
   }

   public boolean isProvideKeytabAllowed(List issues, Stage.Context context) {
      if (!this.isProvideKeytabSupported()) {
         issues.add(context.createConfigIssue(KafkaDestinationGroups.KAFKA.name(), "provideKeytab", KafkaErrors.KAFKA_12, new Object[0]));
      }

      return this.isProvideKeytabSupported();
   }

   protected boolean isProvideKeytabSupported() {
      return false;
   }
}

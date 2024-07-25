package com.streamsets.datacollector.security.kafka;

import com.streamsets.datacollector.security.TempKeytabManager;
import com.streamsets.pipeline.api.Configuration;
import com.streamsets.pipeline.api.Stage;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class KafkaKerberosUtil extends TempKeytabManager {
   private static final Logger LOG = LoggerFactory.getLogger(KafkaKerberosUtil.class);
   public static final String KAFKA_KEYTAB_LOCATION_KEY = "kafka.keytab.location";
   public static final String KAFKA_DEFAULT_KEYTAB_LOCATION = "/tmp/sdc";
   public static final String KAFKA_KEYTAB_SUBDIR = "kafka-keytabs";
   private static final String KAFKA_JAAS_CONFIG = "com.sun.security.auth.module.Krb5LoginModule required useKeyTab=true keyTab=\"%s\" principal=\"%s\";";

   public KafkaKerberosUtil(Configuration configuration) throws IllegalStateException {
      super(configuration, "kafka.keytab.location", "/tmp/sdc", "kafka-keytabs");
   }

   public String saveUserKeytab(String userKeytab, String userPrincipal, Map kafkaOptions, List issues, Stage.Context context) {
      try {
         String keytabFileName = this.createTempKeytabFile(userKeytab);
         kafkaOptions.put("sasl.jaas.config", String.format("com.sun.security.auth.module.Krb5LoginModule required useKeyTab=true keyTab=\"%s\" principal=\"%s\";", this.getTempKeytabPath(keytabFileName), userPrincipal));
         return keytabFileName;
      } catch (IllegalStateException | IOException var7) {
         issues.add(context.createConfigIssue("KAFKA", "userKeytab", KafkaKeytabErrors.KAFKA_KEYTAB_01, new Object[]{var7.getMessage(), var7}));
         return null;
      }
   }

   public void deleteUserKeytabIfExists(String keytabFileName, Stage.Context context) {
      try {
         this.deleteTempKeytabFileIfExists(keytabFileName);
      } catch (IllegalStateException | IOException var4) {
         LOG.error("Failed to delete temp keytab file {}: {}", new Object[]{keytabFileName, var4.getMessage(), var4});
      }

   }
}

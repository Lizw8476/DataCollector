package com.streamsets.pipeline.kafka.api;

import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import java.util.List;
import java.util.Map;

public interface SdcKafkaValidationUtil {
   List validateKafkaBrokerConnectionString(List var1, String var2, String var3, String var4, Stage.Context var5);

   List validateZkConnectionString(List var1, String var2, String var3, String var4, Stage.Context var5);

   boolean validateTopicExistence(Stage.Context var1, String var2, String var3, List var4, String var5, String var6, Map var7, List var8, boolean var9);

   int getPartitionCount(String var1, String var2, Map var3, int var4, long var5) throws StageException;

   String getVersion();

   void createTopicIfNotExists(String var1, Map var2, String var3) throws StageException;

   boolean isProvideKeytabAllowed(List var1, Stage.Context var2);
}

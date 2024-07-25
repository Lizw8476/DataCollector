package com.streamsets.pipeline.api;

import com.streamsets.pipeline.api.gateway.GatewayInfo;
import java.util.Map;

public interface PushSource extends ProtoSource {
   int getNumberOfThreads();

   void produce(Map var1, int var2) throws StageException;

   public interface Context extends ProtoSource.Context {
      BatchContext startBatch();

      boolean processBatch(BatchContext var1);

      boolean processBatch(BatchContext var1, String var2, String var3);

      void commitOffset(String var1, String var2);

      DeliveryGuarantee getDeliveryGuarantee();

      String registerApiGateway(GatewayInfo var1);

      void unregisterApiGateway(GatewayInfo var1);
   }
}

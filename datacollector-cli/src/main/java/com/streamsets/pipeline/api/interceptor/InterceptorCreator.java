package com.streamsets.pipeline.api.interceptor;

import com.streamsets.pipeline.api.BlobStore;
import com.streamsets.pipeline.api.DeliveryGuarantee;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.StageType;
import java.util.List;
import java.util.Map;
import java.util.Set;

public interface InterceptorCreator {
   Interceptor create(Context var1);

   List blobStoreResource(BaseContext var1);

   public interface Context extends BaseContext {
      StageType getStageType();

      InterceptorType getInterceptorType();

      StageDef getStageDef();

      String getStageInstanceName();

      Set getStageBehaviorFlags();
   }

   public interface BaseContext {
      String getConfig(String var1);

      BlobStore getBlobStore();

      Map getParameters();

      ExecutionMode getExecutionMode();

      DeliveryGuarantee getDeliveryGuarantee();
   }

   public static enum InterceptorType {
      PRE_STAGE,
      POST_STAGE;

      // $FF: synthetic method
      private static InterceptorType[] $values() {
         return new InterceptorType[]{PRE_STAGE, POST_STAGE};
      }
   }
}

package com.streamsets.datacollector.runner;

import com.google.common.base.Preconditions;
import com.streamsets.datacollector.blobstore.BlobStoreRuntime;
import com.streamsets.datacollector.config.StageConfiguration;
import com.streamsets.datacollector.config.StageDefinition;
import com.streamsets.datacollector.event.dto.PipelineStartEvent;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.pipeline.api.BlobStore;
import com.streamsets.pipeline.api.DeliveryGuarantee;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.StageType;
import com.streamsets.pipeline.api.interceptor.InterceptorCreator;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class InterceptorCreatorContextBuilder {
   private final BlobStore blobStore;
   private final Configuration sdcConf;
   private final Map interceptorConf;
   private ExecutionMode executionMode;
   private DeliveryGuarantee deliveryGuarantee;

   public InterceptorCreatorContextBuilder(BlobStore blobStore, Configuration configuration) {
      this(blobStore, configuration, Collections.emptyList());
   }

   public InterceptorCreatorContextBuilder(BlobStore blobStore, Configuration configuration, List interceptorConf) {
      this.blobStore = blobStore;
      this.sdcConf = configuration;
      this.interceptorConf = this.convertToLookUpMap(interceptorConf);
   }

   private Map convertToLookUpMap(List interceptorConf) {
      Map output = new HashMap();
      if (interceptorConf == null) {
         return output;
      } else {
         Iterator var3 = interceptorConf.iterator();

         while(var3.hasNext()) {
            PipelineStartEvent.InterceptorConfiguration startEvent = (PipelineStartEvent.InterceptorConfiguration)var3.next();
            String key = lookupKey(startEvent.getStageLibrary(), startEvent.getInterceptorClassName());
            Preconditions.checkArgument(!output.containsKey(key), "Duplicate interceptor configuration for: " + key);
            output.put(key, startEvent.getParameters());
         }

         return output;
      }
   }

   public InterceptorCreatorContextBuilder withExecutionMode(ExecutionMode executionMode) {
      this.executionMode = executionMode;
      return this;
   }

   public InterceptorCreatorContextBuilder withDeliveryGuarantee(DeliveryGuarantee deliveryGuarantee) {
      this.deliveryGuarantee = deliveryGuarantee;
      return this;
   }

   public InterceptorCreator.BaseContext buildBaseContext(String stageLibrary, String className) {
      return new BaseContextImpl(new BlobStoreRuntime(Thread.currentThread().getContextClassLoader(), this.blobStore), this.sdcConf, (Map)this.interceptorConf.get(lookupKey(stageLibrary, className)), this.executionMode, this.deliveryGuarantee);
   }

   public InterceptorCreator.Context buildFor(String stageLibrary, String className, StageConfiguration stageConfiguration, StageDefinition stageDefinition, InterceptorCreator.InterceptorType interceptorType) {
      return new ContextImpl(new BlobStoreRuntime(Thread.currentThread().getContextClassLoader(), this.blobStore), this.sdcConf, stageConfiguration, stageDefinition, interceptorType, (Map)this.interceptorConf.get(lookupKey(stageLibrary, className)), this.executionMode, this.deliveryGuarantee);
   }

   private static String lookupKey(String stageLib, String className) {
      return stageLib + "::" + className;
   }

   private static class BaseContextImpl implements InterceptorCreator.BaseContext {
      private final BlobStore blobStore;
      private final Configuration configuration;
      private final Map parameters;
      private final ExecutionMode executionMode;
      private final DeliveryGuarantee deliveryGuarantee;

      private BaseContextImpl(BlobStore blobStore, Configuration configuration, Map parameters, ExecutionMode executionMode, DeliveryGuarantee deliveryGuarantee) {
         this.blobStore = blobStore;
         this.configuration = configuration;
         this.parameters = parameters;
         this.executionMode = executionMode;
         this.deliveryGuarantee = deliveryGuarantee;
      }

      public String getConfig(String configName) {
         return this.configuration.get(configName, null);
      }

      public BlobStore getBlobStore() {
         return this.blobStore;
      }

      public Map getParameters() {
         return this.parameters;
      }

      public ExecutionMode getExecutionMode() {
         return this.executionMode;
      }

      public DeliveryGuarantee getDeliveryGuarantee() {
         return this.deliveryGuarantee;
      }

      // $FF: synthetic method
      BaseContextImpl(BlobStore x0, Configuration x1, Map x2, ExecutionMode x3, DeliveryGuarantee x4, Object x5) {
         this(x0, x1, x2, x3, x4);
      }
   }

   private static class ContextImpl extends BaseContextImpl implements InterceptorCreator.Context {
      private final InterceptorCreator.InterceptorType interceptorType;
      private final StageConfiguration stageConfiguration;
      private final StageDefinition stageDefinition;
      private final Set stageBehaviorFlags;

      private ContextImpl(BlobStore blobStore, Configuration configuration, StageConfiguration stageConfiguration, StageDefinition stageDefinition, InterceptorCreator.InterceptorType interceptorType, Map parameters, ExecutionMode executionMode, DeliveryGuarantee deliveryGuarantee) {
         super(blobStore, configuration, parameters, executionMode, deliveryGuarantee, null);
         this.stageConfiguration = stageConfiguration;
         this.stageDefinition = stageDefinition;
         this.interceptorType = interceptorType;
         if (stageDefinition.getStageDef() == null) {
            this.stageBehaviorFlags = Collections.emptySet();
         } else {
            this.stageBehaviorFlags = Collections.unmodifiableSet(new HashSet(Arrays.asList(stageDefinition.getStageDef().flags())));
         }

      }

      public StageType getStageType() {
         return this.stageDefinition.getType();
      }

      public InterceptorCreator.InterceptorType getInterceptorType() {
         return this.interceptorType;
      }

      public StageDef getStageDef() {
         return this.stageDefinition.getStageDef();
      }

      public String getStageInstanceName() {
         return this.stageConfiguration.getInstanceName();
      }

      public Set getStageBehaviorFlags() {
         return this.stageBehaviorFlags;
      }

      // $FF: synthetic method
      ContextImpl(BlobStore x0, Configuration x1, StageConfiguration x2, StageDefinition x3, InterceptorCreator.InterceptorType x4, Map x5, ExecutionMode x6, DeliveryGuarantee x7, Object x8) {
         this(x0, x1, x2, x3, x4, x5, x6, x7);
      }
   }
}

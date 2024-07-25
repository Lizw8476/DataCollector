package com.streamsets.datacollector.execution;

import com.streamsets.datacollector.execution.metering.MeteringParametersImpl;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public class StartPipelineContextBuilder {
   private final String user;
   private String email;
   private List groups = Collections.emptyList();
   private Map runtimeParameters = null;
   private List interceptorConfigurations = Collections.emptyList();
   private MeteringParameters meteringParameters;

   public StartPipelineContextBuilder(String name) {
      this.meteringParameters = MeteringParametersImpl.EMPTY;
      this.user = name;
   }

   public StartPipelineContextBuilder withEmail(String email) {
      this.email = email;
      return this;
   }

   public StartPipelineContextBuilder withGroups(List groups) {
      this.groups = groups;
      return this;
   }

   public StartPipelineContextBuilder withRuntimeParameters(Map runtimeParameters) {
      this.runtimeParameters = runtimeParameters;
      return this;
   }

   public StartPipelineContextBuilder withInterceptorConfigurations(List configs) {
      if (configs != null) {
         this.interceptorConfigurations = configs;
      }

      return this;
   }

   public StartPipelineContextBuilder withMeteringParameters(MeteringParameters meteringParameters) {
      this.meteringParameters = meteringParameters;
      return this;
   }

   public Runner.StartPipelineContext build() {
      return new StartPipelineContextImpl(this.user, this.groups, this.email, this.runtimeParameters, this.interceptorConfigurations, this.meteringParameters);
   }

   private static class StartPipelineContextImpl implements Runner.StartPipelineContext {
      private final String user;
      private final List groups;
      private final String email;
      private final Map runtimeParameters;
      private final List interceptorConfigurations;
      private final MeteringParameters meteringParameters;

      StartPipelineContextImpl(String user, List groups, String email, Map runtimeParameters, List interceptorConfigurations, MeteringParameters meteringParameters) {
         this.user = user;
         this.groups = groups;
         this.email = email;
         this.runtimeParameters = runtimeParameters;
         this.interceptorConfigurations = interceptorConfigurations;
         this.meteringParameters = meteringParameters;
      }

      public String getUser() {
         return this.user;
      }

      public List getGroups() {
         return this.groups;
      }

      public String getEmail() {
         return this.email;
      }

      public Map getRuntimeParameters() {
         return this.runtimeParameters;
      }

      public List getInterceptorConfigurations() {
         return this.interceptorConfigurations;
      }

      public MeteringParameters getMeteringParameters() {
         return this.meteringParameters;
      }
   }
}

package com.streamsets.datacollector.validation;

import com.streamsets.pipeline.api.ErrorCode;

public abstract class IssueCreator {
   public abstract Issue create(ErrorCode var1, Object... var2);

   public abstract Issue create(String var1, ErrorCode var2, Object... var3);

   public abstract Issue create(String var1, String var2, ErrorCode var3, Object... var4);

   public abstract IssueCreator forService(String var1);

   private IssueCreator() {
   }

   public static IssueCreator getPipeline() {
      return new IssueCreator() {
         public Issue create(ErrorCode error, Object... args) {
            return new Issue(null, null, null, null, error, args);
         }

         public Issue create(String configGroup, String configName, ErrorCode error, Object... args) {
            return new Issue(null, null, configGroup, configName, error, args);
         }

         public IssueCreator forService(String serviceName) {
            throw new IllegalStateException("Pipeline can't have declared service.");
         }

         public Issue create(String configGroup, ErrorCode error, Object... args) {
            return new Issue(null, null, configGroup, null, error, args);
         }
      };
   }

   public static IssueCreator getStage(final String instanceName) {
      return new IssueCreator() {
         public Issue create(ErrorCode error, Object... args) {
            return new Issue(instanceName, null, null, null, error, args);
         }

         public Issue create(String configGroup, String configName, ErrorCode error, Object... args) {
            return new Issue(instanceName, null, configGroup, configName, error, args);
         }

         public IssueCreator forService(String serviceName) {
            return getService(instanceName, serviceName);
         }

         public Issue create(String configGroup, ErrorCode error, Object... args) {
            return new Issue(instanceName, null, configGroup, null, error, args);
         }
      };
   }

   public static IssueCreator getService(final String instanceName, final String serviceName) {
      return new IssueCreator() {
         public Issue create(ErrorCode error, Object... args) {
            return new Issue(instanceName, serviceName, null, null, error, args);
         }

         public Issue create(String configGroup, String configName, ErrorCode error, Object... args) {
            return new Issue(instanceName, serviceName, configGroup, configName, error, args);
         }

         public IssueCreator forService(String serviceNamex) {
            throw new IllegalStateException("Service can't have declared service.");
         }

         public Issue create(String configGroup, ErrorCode error, Object... args) {
            return new Issue(instanceName, serviceName, configGroup, null, error, args);
         }
      };
   }

   // $FF: synthetic method
   IssueCreator(Object x0) {
      this();
   }
}

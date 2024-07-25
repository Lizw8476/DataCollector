package com.streamsets.pipeline.api;

import java.util.List;
import java.util.Map;

public interface StageUpgrader {
   default List upgrade(List configs, Context context) throws StageException {
      return this.upgrade(context.getLibrary(), context.getStageName(), context.getStageInstance(), context.getFromVersion(), context.getToVersion(), configs);
   }

   default List upgrade(List configs, ExtendedContext context) throws StageException {
      return this.upgrade(configs, (Context)context);
   }

   /** @deprecated */
   @Deprecated
   default List upgrade(String library, String stageName, String stageInstance, int fromVersion, int toVersion, List configs) throws StageException {
      return configs;
   }

   public interface Context {
      String getLibrary();

      String getStageName();

      String getStageInstance();

      int getFromVersion();

      int getToVersion();

      void registerService(Class var1, List var2);
   }

   public interface ExtendedContext extends Context {
      Map getExtraConfigs();
   }

   public static class Default implements StageUpgrader {
      public List upgrade(List configs, Context context) throws StageException {
         throw new StageException(StageUpgrader.Error.UPGRADER_00, new Object[]{context.getLibrary(), context.getStageName(), context.getStageInstance()});
      }
   }

   @GenerateResourceBundle
   public static enum Error implements ErrorCode {
      UPGRADER_00("Upgrader not implemented for stage '{}:{}' instance '{}'"),
      UPGRADER_01("Cannot upgrade stage '{}:{}' instance '{}' from version '{}' to version '{}'");

      private final String message;

      private Error(String message) {
         this.message = message;
      }

      public String getCode() {
         return this.name();
      }

      public String getMessage() {
         return this.message;
      }

      // $FF: synthetic method
      private static Error[] $values() {
         return new Error[]{UPGRADER_00, UPGRADER_01};
      }
   }
}

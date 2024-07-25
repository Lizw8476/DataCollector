package com.streamsets.datacollector.cli.sch;

import com.streamsets.datacollector.main.MainStandalonePipelineManagerModule;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.main.RuntimeModule;
import com.streamsets.datacollector.util.Configuration;
import dagger.ObjectGraph;
import io.airlift.airline.Option;

public abstract class AbstractCommand implements Runnable {
   @Option(
      name = {"-u", "--user"},
      description = "Username",
      required = true
   )
   private String userID;
   @Option(
      name = {"-p", "--password"},
      description = "Password",
      required = true
   )
   private String userPassword;
   @Option(
      name = {"--token-file-path"},
      description = "Path to file where SCH app token should be stored",
      required = false
   )
   private String tokenFilePath;
   @Option(
      name = {"--skip-config-update"},
      description = "Do not update dpm.properties configuration file.",
      required = false
   )
   private boolean skipConfigUpdate;
   @Option(
      name = {"--product"},
      description = "Product name (ex: sdc, transformer, etc.)",
      allowedValues = {"sdc", "transformer"}
   )
   private String productName = "sdc";
   private RuntimeInfo runtimeInfo;
   private Configuration configuration;

   protected String getUserID() {
      return this.userID;
   }

   protected String getUserPassword() {
      return this.userPassword;
   }

   protected String getTokenFilePath() {
      return this.tokenFilePath;
   }

   protected boolean isSkipConfigUpdate() {
      return this.skipConfigUpdate;
   }

   protected String getProductName() {
      return this.productName;
   }

   protected String getOrganization() {
      String[] parts = this.userID.split("@");
      if (parts.length != 2) {
         throw new RuntimeException("Expected username in format name@organization.");
      } else {
         return parts[1];
      }
   }

   protected RuntimeInfo getRuntimeInfo() {
      return this.runtimeInfo;
   }

   protected Configuration getConfiguration() {
      return this.configuration;
   }

   public void run() {
      RuntimeModule.setProductName(this.getProductName());
      RuntimeModule.setPropertyPrefix(this.getProductName());
      ObjectGraph dagger = ObjectGraph.create(new Object[]{MainStandalonePipelineManagerModule.class});
      this.runtimeInfo = (RuntimeInfo)dagger.get(RuntimeInfo.class);
      this.configuration = (Configuration)dagger.get(Configuration.class);

      try {
         this.executeAction();
      } catch (Exception var3) {
         throw new RuntimeException(var3);
      }
   }

   protected abstract void executeAction() throws Exception;
}

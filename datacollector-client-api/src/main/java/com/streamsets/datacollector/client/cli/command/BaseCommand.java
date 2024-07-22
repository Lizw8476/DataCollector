package com.streamsets.datacollector.client.cli.command;

import com.google.common.collect.ImmutableList;
import com.streamsets.datacollector.client.ApiClient;
import io.airlift.airline.Option;
import io.airlift.airline.OptionType;
import java.util.List;

public class BaseCommand implements Runnable {
   private static List allowedAuthTypes = ImmutableList.of("none", "basic", "digest", "form", "dpm");
   @Option(
      type = OptionType.GLOBAL,
      name = {"-U", "--url"},
      description = "Data Collector URL",
      required = true
   )
   public String sdcURL;
   @Option(
      type = OptionType.GLOBAL,
      name = {"-u", "--user"},
      description = "Data Collector User",
      required = false
   )
   public String sdcUser;
   @Option(
      type = OptionType.GLOBAL,
      name = {"-p", "--password"},
      description = "Data Collector password",
      required = false
   )
   public String sdcPassword;
   @Option(
      type = OptionType.GLOBAL,
      name = {"-a", "--auth-type"},
      description = "Data Collector Authentication Type",
      allowedValues = {"none", "basic", "digest", "form", "dpm"},
      required = false
   )
   public String sdcAuthType;
   @Option(
      name = {"--stack"},
      description = "Print a stack trace when exiting with a warning or fatal error.",
      required = false
   )
   public boolean printStackTrace;
   @Option(
      type = OptionType.GLOBAL,
      name = {"-D", "--dpmURL"},
      description = "DPM URL",
      required = false
   )
   public String dpmURL;

   public void run() {
      System.out.println(this.getClass().getSimpleName());
   }

   public ApiClient getApiClient() {
      if (this.sdcAuthType == null) {
         this.sdcAuthType = "form";
      } else if (!allowedAuthTypes.contains(this.sdcAuthType)) {
         throw new RuntimeException("Invalid Authentication Type");
      }

      if (this.sdcUser == null) {
         this.sdcUser = "admin";
      }

      if (this.sdcPassword == null) {
         this.sdcPassword = "admin";
      }

      if (this.dpmURL == null && this.sdcAuthType.equals("dpm")) {
         this.dpmURL = "https://cloud.streamsets.com";
      }

      ApiClient apiClient = new ApiClient(this.sdcAuthType);
      apiClient.setUserAgent("SDC CLI");
      apiClient.setBasePath(this.sdcURL + "/rest");
      apiClient.setUsername(this.sdcUser);
      apiClient.setPassword(this.sdcPassword);
      apiClient.setDPMBaseURL(this.dpmURL);
      return apiClient;
   }
}

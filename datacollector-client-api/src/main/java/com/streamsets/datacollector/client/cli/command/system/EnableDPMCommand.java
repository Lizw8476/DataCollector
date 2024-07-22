package com.streamsets.datacollector.client.cli.command.system;

import com.streamsets.datacollector.client.ApiException;
import com.streamsets.datacollector.client.api.SystemApi;
import com.streamsets.datacollector.client.cli.command.BaseCommand;
import com.streamsets.datacollector.client.model.DPMInfoJson;
import io.airlift.airline.Command;
import io.airlift.airline.Option;
import java.util.Arrays;

@Command(
   name = "enableDPM",
   description = "Enable DPM"
)
public class EnableDPMCommand extends BaseCommand {
   @Option(
      name = {"--dpmUrl"},
      description = "DPM URL",
      required = true
   )
   public String dpmBaseURL;
   @Option(
      name = {"--dpmUser"},
      description = "DPM User ID",
      required = true
   )
   public String dpmUserID;
   @Option(
      name = {"--dpmPassword"},
      description = "DPM password",
      required = true
   )
   public String dpmUserPassword;
   @Option(
      name = {"--labels"},
      description = "Labels to report the remote control system",
      required = false
   )
   public String labels;

   public void run() {
      try {
         SystemApi systemApi = new SystemApi(this.getApiClient());
         String organization = this.getOrganizationId();
         if (organization == null) {
            System.out.println("DPM User ID must be <ID>@<Organization ID>");
            return;
         }

         DPMInfoJson dpmInfo = new DPMInfoJson();
         dpmInfo.setBaseURL(this.dpmBaseURL);
         dpmInfo.setUserID(this.dpmUserID);
         dpmInfo.setUserPassword(this.dpmUserPassword);
         dpmInfo.setOrganization(organization);
         if (this.labels != null && this.labels.trim().length() > 0) {
            dpmInfo.setLabels(Arrays.asList(this.labels.split(",")));
         }

         String str = systemApi.enableDPM(dpmInfo);
         String[] updated = str.split("<>");
         if (2 != updated.length) {
            throw new ApiException("Enable DPM command failed.");
         }

         boolean tokenUpdated = Boolean.parseBoolean(updated[0]);
         boolean dpmPropUpdated = Boolean.parseBoolean(updated[1]);
         if (tokenUpdated && dpmPropUpdated) {
            System.out.println("Successfully generated application token and updated the file 'etc/application-token.txt' and 'etc/dpm.properties'. Restart the Data Collector to register Application Token.");
         } else if (tokenUpdated) {
            System.out.println("Successfully generated application token and updated the file 'etc/application-token.txt'. And 'etc/dpm.properties' is unaltered. Restart the Data Collector to register Application Token.");
         } else if (dpmPropUpdated) {
            System.out.println("Failed to update 'etc/application-token.txt'. Updated 'etc/dpm.properties'.");
         } else {
            System.out.println("Failed to update 'etc/application-token.txt' and 'etc/dpm.properties'.");
         }
      } catch (Exception var8) {
         if (this.printStackTrace) {
            var8.printStackTrace();
         } else {
            System.out.println(var8.getMessage());
         }
      }

   }

   private String getOrganizationId() {
      if (this.dpmUserID != null) {
         String[] parts = this.dpmUserID.split("@");
         if (parts.length == 2) {
            return parts[1];
         }
      }

      return null;
   }
}

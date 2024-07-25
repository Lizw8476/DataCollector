package com.streamsets.datacollector.inspector.categories;

import com.google.common.collect.ImmutableList;
import com.streamsets.datacollector.inspector.HealthCategory;
import com.streamsets.datacollector.inspector.model.HealthCategoryResult;
import com.streamsets.datacollector.inspector.model.HealthCheck;
import com.streamsets.datacollector.util.ProcessUtil;
import java.net.MalformedURLException;
import java.net.URL;
import java.util.List;
import org.apache.commons.lang.StringUtils;
import org.apache.commons.lang.exception.ExceptionUtils;

public class NetworkHealthCategory implements HealthCategory {
   private static final String HOST_KEY = "health_inspector.network.host";
   private static final String HOST_DEFAULT = "www.streamsets.com";
   private static final String PING = "Ping";
   private static final String TRACEROUTE = "Traceroute";
   private static final String EXTERNAL_IP = "External IP address";
   private static final String EXTERNAL_IP_URL = "https://api.ipify.org";
   private static final String SCH_NOT_FOUND = "No Control Hub found";
   private static final String PING_SCH = "Ping to Control Hub";
   private static final String TRACEROUTE_SCH = "Traceroute to Control Hub";
   private static final String TRUE = "true";
   private static final String TRACEROUTE_NOT_EXECUTED = "Could not execute traceroute.\n\nThe Traceroute test requires access to the traceroute command. Usually '/usr/sbin/traceroute'. Traceroute requires higher user privileges and is often removed from systems as a security precaution. Therefore, this error can generally be ignored.";
   private static final String PING_NOT_EXECUTED = "Could not execute ping.\n\nThe Ping test requires access to the ping command. Usually '/usr/sbin/ping'. Ping requires higher user privileges and is often removed from systems as a security precaution. Therefore, this error can generally be ignored.";
   private static final String EXTERNAL_IP_NOT_EXECUTED = "Could not execute curl.\n\nThis test requires access to the curl command. Usually '/usr/bin/curl'. Curl may not be installed in your system. Therefore, this error can generally be ignored.";

   public String getName() {
      return "Networking";
   }

   public HealthCategoryResult inspectHealth(HealthCategory.Context context) {
      HealthCategoryResult.Builder builder = new HealthCategoryResult.Builder(this);
      String host = context.getConfiguration().get("health_inspector.network.host", "www.streamsets.com");
      this.processRequest(builder, "Ping", "Ping to " + host, this.getPingCommand(host));
      this.processRequest(builder, "Traceroute", "Traceroute to " + host, this.getTracerouteCommand(host));
      this.processRequest(builder, "External IP address", "Curl to https://api.ipify.org", this.getCurlCommand("https://api.ipify.org"));
      String schUrl = context.getConfiguration().get("dpm.base.url", "No Control Hub found");
      String dpmEnabled = context.getConfiguration().get("dpm.enabled", "false");
      this.inspectSchHealth(schUrl, dpmEnabled, builder);
      return builder.build();
   }

   private ProcessUtil.Output runCommand(List command) {
      return ProcessUtil.executeCommandAndLoadOutput(command, 5L);
   }

   private void addHealthCheck(HealthCategoryResult.Builder builder, String name, String description, ProcessUtil.Output output) {
      builder.addHealthCheck(name, output.success ? HealthCheck.Severity.GREEN : HealthCheck.Severity.RED).withDescription(description).withDetails(output);
   }

   private void addHealthCheck(HealthCategoryResult.Builder builder, String name, String description, String details) {
      builder.addHealthCheck(name, HealthCheck.Severity.RED).withDescription(description).withDetails(details);
   }

   private void inspectSchHealth(String schUrl, String dpmEnabled, HealthCategoryResult.Builder builder) {
      boolean isSchEnabled = false;
      String message = "No Control Hub found";
      if ("true".equals(dpmEnabled) && !"No Control Hub found".equals(schUrl)) {
         try {
            String schHost = (new URL(schUrl)).getHost();
            this.processRequest(builder, "Ping", "Ping to Control Hub", this.getPingCommand(schHost));
            this.processRequest(builder, "Traceroute", "Traceroute to Control Hub", this.getTracerouteCommand(schHost));
            isSchEnabled = true;
         } catch (MalformedURLException var7) {
            message = ExceptionUtils.getMessage(var7);
         }
      }

      if (!isSchEnabled) {
         builder.addHealthCheck("Ping", HealthCheck.Severity.RED).withDescription("Ping to Control Hub").withDetails(message);
         builder.addHealthCheck("Traceroute", HealthCheck.Severity.RED).withDescription("Traceroute to Control Hub").withDetails(message);
      }

   }

   private List getPingCommand(String host) {
      return ImmutableList.of("ping", "-v", "-t", "2", host);
   }

   private List getTracerouteCommand(String host) {
      return ImmutableList.of("traceroute", "-w", "1", "-q", "1", host);
   }

   private List getCurlCommand(String url) {
      return ImmutableList.of("curl", url);
   }

   private void processRequest(HealthCategoryResult.Builder builder, String name, String description, List command) {
      ProcessUtil.Output output = this.runCommand(command);
      if (!output.success && StringUtils.isEmpty(output.stderr) && StringUtils.isEmpty(output.stdout)) {
         this.addHealthCheck(builder, name, description, this.getCommandNotExecutedDetail(name));
      } else {
         this.addHealthCheck(builder, name, description, output);
      }

   }

   private String getCommandNotExecutedDetail(String name) {
      if ("Ping".equals(name)) {
         return "Could not execute ping.\n\nThe Ping test requires access to the ping command. Usually '/usr/sbin/ping'. Ping requires higher user privileges and is often removed from systems as a security precaution. Therefore, this error can generally be ignored.";
      } else if ("Traceroute".equals(name)) {
         return "Could not execute traceroute.\n\nThe Traceroute test requires access to the traceroute command. Usually '/usr/sbin/traceroute'. Traceroute requires higher user privileges and is often removed from systems as a security precaution. Therefore, this error can generally be ignored.";
      } else {
         return "External IP address".equals(name) ? "Could not execute curl.\n\nThis test requires access to the curl command. Usually '/usr/bin/curl'. Curl may not be installed in your system. Therefore, this error can generally be ignored." : "";
      }
   }
}

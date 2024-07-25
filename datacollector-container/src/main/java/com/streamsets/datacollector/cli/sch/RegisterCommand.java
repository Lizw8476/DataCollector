package com.streamsets.datacollector.cli.sch;

import com.streamsets.datacollector.restapi.bean.DPMInfoJson;
import io.airlift.airline.Command;
import io.airlift.airline.Option;
import java.util.Arrays;
import java.util.Collections;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Command(
   name = "register",
   description = "Register this Data Collector in Control Hub."
)
public class RegisterCommand extends AbstractCommand {
   private static final Logger logger = LoggerFactory.getLogger(RegisterCommand.class);
   @Option(
      name = {"-l", "--url"},
      description = "Control Hub URL",
      required = true
   )
   private String baseURL;
   @Option(
      name = {"--labels"},
      description = "Comma separate list of labels that the Data Collector should be registered with"
   )
   private String labels;

   protected void executeAction() throws Exception {
      DPMInfoJson infoJson = new DPMInfoJson();
      infoJson.setBaseURL(this.baseURL);
      infoJson.setUserID(this.getUserID());
      infoJson.setUserPassword(this.getUserPassword());
      infoJson.setOrganization(this.getOrganization());
      infoJson.setLabels(Collections.emptyList());
      if (this.labels != null) {
         infoJson.setLabels(Arrays.asList(this.labels.split(",")));
      }

      SchAdmin.enableDPM(infoJson, new SchAdmin.Context(this.getRuntimeInfo(), this.getConfiguration(), this.isSkipConfigUpdate(), this.getTokenFilePath()));
      logger.info("SCH registration successful. Please restart {} to complete.", this.getRuntimeInfo().getProductName());
   }
}

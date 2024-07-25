package com.streamsets.datacollector.cli.sch;

import io.airlift.airline.Command;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Command(
   name = "unregister",
   description = "Unregister this Data Collector from Control Hub."
)
public class UnregisterCommand extends AbstractCommand {
   private static final Logger logger = LoggerFactory.getLogger(UnregisterCommand.class);

   protected void executeAction() throws Exception {
      SchAdmin.disableDPM(this.getUserID(), this.getUserPassword(), this.getOrganization(), new SchAdmin.Context(this.getRuntimeInfo(), this.getConfiguration(), this.isSkipConfigUpdate(), this.getTokenFilePath()));
      logger.info("SCH registration successfully removed. Please restart {} to complete.", this.getRuntimeInfo().getProductName());
   }
}

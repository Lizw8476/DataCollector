package com.streamsets.datacollector.client.cli.command.definitions;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.streamsets.datacollector.client.api.DefinitionsApi;
import com.streamsets.datacollector.client.cli.command.BaseCommand;
import com.streamsets.pipeline.api.HideStage;
import io.airlift.airline.Command;
import io.airlift.airline.Option;

@Command(
   name = "list",
   description = "Definitions Command"
)
public class DefinitionsCommand extends BaseCommand {
   @Option(
      name = {"--schemaVersion"},
      description = "Definitions schema version",
      required = false
   )
   public int schemaVersion = 1;

   public void run() {
      try {
         DefinitionsApi definitionsApi = new DefinitionsApi(this.getApiClient());
         ObjectMapper mapper = new ObjectMapper();
         mapper.configure(SerializationFeature.INDENT_OUTPUT, true);
         System.out.println(mapper.writeValueAsString(definitionsApi.getDefinitions((HideStage.Type)null, this.schemaVersion)));
      } catch (Exception var3) {
         if (this.printStackTrace) {
            var3.printStackTrace();
         } else {
            System.out.println(var3.getMessage());
         }

         System.exit(1);
      }

   }
}

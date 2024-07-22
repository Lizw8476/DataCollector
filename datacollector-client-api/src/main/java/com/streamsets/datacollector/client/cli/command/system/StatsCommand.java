package com.streamsets.datacollector.client.cli.command.system;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.google.common.base.Strings;
import com.streamsets.datacollector.client.api.SystemApi;
import com.streamsets.datacollector.client.cli.command.BaseCommand;
import io.airlift.airline.Command;
import io.airlift.airline.Option;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.OpenOption;
import java.nio.file.Paths;

@Command(
   name = "stats",
   description = "Returns Data Collector Stats"
)
public class StatsCommand extends BaseCommand {
   @Option(
      name = {"-f", "--file"},
      description = "Write results to given file.",
      required = false
   )
   public String file;

   public void run() {
      try {
         SystemApi systemApi = new SystemApi(this.getApiClient());
         ObjectMapper mapper = new ObjectMapper();
         mapper.configure(SerializationFeature.INDENT_OUTPUT, true);
         String output = mapper.writeValueAsString(systemApi.getStats());
         if (Strings.isNullOrEmpty(this.file)) {
            System.out.println(output);
         } else {
            System.out.println("Writing output to file: " + this.file);
            Files.write(Paths.get(this.file), output.getBytes(StandardCharsets.UTF_8), new OpenOption[0]);
         }
      } catch (Exception var4) {
         if (this.printStackTrace) {
            var4.printStackTrace();
         } else {
            System.out.println(var4.getMessage());
         }
      }

   }
}

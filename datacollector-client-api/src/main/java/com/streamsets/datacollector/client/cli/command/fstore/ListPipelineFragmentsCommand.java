package com.streamsets.datacollector.client.cli.command.fstore;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.streamsets.datacollector.client.api.FragmentStoreApi;
import com.streamsets.datacollector.client.api.StoreApi;
import com.streamsets.datacollector.client.cli.command.BaseCommand;
import com.streamsets.datacollector.client.model.Order;
import com.streamsets.datacollector.client.model.PipelineOrderByFields;
import io.airlift.airline.Command;
import io.airlift.airline.Option;

@Command(
   name = "list",
   description = "List all available PipelineFragments info"
)
public class ListPipelineFragmentsCommand extends BaseCommand {
   @Option(
      name = {"--filterText"},
      description = "Filter Text",
      required = false
   )
   public String filterText;
   @Option(
      name = {"--label"},
      description = "PipelineFragment Label",
      required = false
   )
   public String label;
   @Option(
      name = {"--offset"},
      description = "offset",
      required = false
   )
   public int offset = 0;
   @Option(
      name = {"--length"},
      description = "length",
      required = false
   )
   public int length = -1;
   @Option(
      name = {"--orderBy"},
      description = "Order the results by column. Supported values - NAME/LAST_MODIFIED/CREATED/STATUS",
      required = false
   )
   public String orderBy = "NAME";
   @Option(
      name = {"--order"},
      description = "Sort order. Supported values - ASC/DESC",
      required = false
   )
   public String order = "ASC";
   @Option(
      name = {"--includeStatus"},
      description = "includeStatus",
      required = false
   )
   public boolean includeStatus;

   public void run() {
      try {
         FragmentStoreApi storeApi = new FragmentStoreApi(this.getApiClient());
         ObjectMapper mapper = new ObjectMapper();
         mapper.configure(SerializationFeature.INDENT_OUTPUT, true);
         System.out.println(mapper.writeValueAsString(storeApi.getPipelineFragments(this.filterText, this.label, this.offset, this.length, PipelineOrderByFields.valueOf(this.orderBy), Order.valueOf(this.order), this.includeStatus)));
      } catch (Exception var3) {
         if (this.printStackTrace) {
            var3.printStackTrace();
         } else {
            System.out.println(var3.getMessage());
         }
      }

   }
}

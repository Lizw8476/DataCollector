package com.streamsets.datacollector.creation.explorer;

import com.streamsets.systemexplorer.api.ExplorerSchema;
import com.streamsets.systemexplorer.api.ExplorerSchema.ElementBuilder;

public class SnowflakeExplorerSchema extends ExplorerSchema {
   public static final String WAREHOUSE = "warehouse";
   public static final String ROLE = "role";
   public static final String DATABASE = "database";
   public static final String SCHEMA = "schema";

   public SnowflakeExplorerSchema() {
      super(((ExplorerSchema.ElementBuilder.LastAtomBuilder)ElementBuilder.atom("warehouse").icon("warehouse.svg")).endAtom(), new ExplorerSchema.Element[]{((ExplorerSchema.ElementBuilder.LastAtomBuilder)ElementBuilder.atom("role").icon("role.svg")).endAtom(), ((ExplorerSchema.ElementBuilder.LastSetBuilder)((ExplorerSchema.ElementBuilder.AtomBuilder)((ExplorerSchema.ElementBuilder.LastSetBuilder)ElementBuilder.set("database").icon("database.svg")).atom("schema").icon("schema.svg")).endAtom()).endSet()});
   }
}

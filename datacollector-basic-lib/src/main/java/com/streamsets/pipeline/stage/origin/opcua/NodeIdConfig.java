package com.streamsets.pipeline.stage.origin.opcua;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;

public class NodeIdConfig {
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Field Name",
      displayMode = DisplayMode.BASIC
   )
   public String field;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Identifier",
      defaultValue = "",
      description = "The identifier for a node in the address space of an OPC UA server",
      displayMode = DisplayMode.BASIC
   )
   public String identifier = "";
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Identifier Type",
      description = "The format and data type of the identifier",
      defaultValue = "NUMERIC",
      displayMode = DisplayMode.BASIC
   )
   @ValueChooserModel(IdentifierTypeChooserValues.class)
   public IdentifierType identifierType;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "0",
      label = "Namespace Index",
      description = "The index an OPC UA server uses for a namespace URI",
      min = 0L,
      displayMode = DisplayMode.BASIC
   )
   public int namespaceIndex;

   public NodeIdConfig() {
      this.identifierType = IdentifierType.NUMERIC;
      this.namespaceIndex = 0;
   }

   public String toString() {
      return "field:" + this.field + ", identifier:" + this.identifier + ", identifierType: " + this.identifierType + ",namespaceIndex: " + this.namespaceIndex;
   }
}

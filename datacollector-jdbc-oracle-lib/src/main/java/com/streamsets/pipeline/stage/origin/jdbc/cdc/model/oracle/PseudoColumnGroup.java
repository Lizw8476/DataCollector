package com.streamsets.pipeline.stage.origin.jdbc.cdc.model.oracle;

public enum PseudoColumnGroup {
   STANDARD("Standard Query"),
   HIERARCHICAL("Hierarchical Query"),
   SEQUENCE("Sequence"),
   VERSION("Version Query");

   private final String group;

   private PseudoColumnGroup(String group) {
      this.group = group;
   }

   public String getGroup() {
      return this.group;
   }

   // $FF: synthetic method
   private static PseudoColumnGroup[] $values() {
      return new PseudoColumnGroup[]{STANDARD, HIERARCHICAL, SEQUENCE, VERSION};
   }
}

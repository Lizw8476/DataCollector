package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle;

import java.util.HashMap;
import java.util.Map;

public enum Pseudocolumn {
   COLUMN_VALUE("column_value", PseudocolumnType.STANDARD),
   OBJECT_ID("object_id", PseudocolumnType.STANDARD),
   OBJECT_VALUE("object_value", PseudocolumnType.STANDARD),
   ORA_ROWSCN("ora_rowscn", PseudocolumnType.STANDARD),
   ROWID("rowid", PseudocolumnType.STANDARD),
   ROWNUM("rownum", PseudocolumnType.STANDARD),
   XMLDATA("xmldata", PseudocolumnType.STANDARD),
   CONNECT_BY_ISCYCLE("connect_by_iscycle", PseudocolumnType.HIERARCHICAL),
   CONNECT_BY_ISLEAF("connect_by_isleaf", PseudocolumnType.HIERARCHICAL),
   LEVEL("level", PseudocolumnType.HIERARCHICAL),
   CURRVAL("currval", PseudocolumnType.SEQUENCE),
   NEXTVAL("nextval", PseudocolumnType.SEQUENCE),
   VERSIONS_STARTSCN("versions_startscn", PseudocolumnType.VERSION),
   VERSIONS_STARTTIME("versions_starttime", PseudocolumnType.VERSION),
   VERSIONS_ENDSCN("versions_endscn", PseudocolumnType.VERSION),
   VERSIONS_ENDTIME("versions_endtime", PseudocolumnType.VERSION),
   VERSIONS_XID("versions_xid", PseudocolumnType.VERSION),
   VERSIONS_OPERATION("versions_operation", PseudocolumnType.VERSION);

   private final PseudocolumnType type;
   private final String name;
   private static final Map map = new HashMap();

   private Pseudocolumn(String name, PseudocolumnType type) {
      this.name = name;
      this.type = type;
   }

   public String getName() {
      return this.name;
   }

   public PseudocolumnType getType() {
      return this.type;
   }

   public static final Pseudocolumn obtainPseudoclumnByName(String name) {
      return name == null ? null : (Pseudocolumn)map.get(name.toLowerCase());
   }

   // $FF: synthetic method
   private static Pseudocolumn[] $values() {
      return new Pseudocolumn[]{COLUMN_VALUE, OBJECT_ID, OBJECT_VALUE, ORA_ROWSCN, ROWID, ROWNUM, XMLDATA, CONNECT_BY_ISCYCLE, CONNECT_BY_ISLEAF, LEVEL, CURRVAL, NEXTVAL, VERSIONS_STARTSCN, VERSIONS_STARTTIME, VERSIONS_ENDSCN, VERSIONS_ENDTIME, VERSIONS_XID, VERSIONS_OPERATION};
   }

   static {
      Pseudocolumn[] var0 = values();
      int var1 = var0.length;

      for(int var2 = 0; var2 < var1; ++var2) {
         Pseudocolumn pseudocolumn = var0[var2];
         map.put(pseudocolumn.name, pseudocolumn);
      }

   }
}

package com.streamsets.pipeline.stage.origin.jdbc.cdc.model.oracle;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view.TableColumn;
import java.util.LinkedHashMap;
import java.util.Map;

public enum PseudoColumn {
   COLUMN_VALUE("column_value", PseudoColumnGroup.STANDARD, OracleDataType.VARCHAR2, OracleDataType.XMLTYPE),
   OBJECT_ID("object_id", PseudoColumnGroup.STANDARD, OracleDataType.INTEGER, OracleDataType.INTEGER),
   OBJECT_VALUE("object_value", PseudoColumnGroup.STANDARD, OracleDataType.VARCHAR2, OracleDataType.VARCHAR2),
   ORA_ROWSCN("ora_rowscn", PseudoColumnGroup.STANDARD, OracleDataType.DECIMAL, OracleDataType.DECIMAL),
   ROWID("rowid", PseudoColumnGroup.STANDARD, OracleDataType.VARCHAR, OracleDataType.ROWID),
   ROWNUM("rownum", PseudoColumnGroup.STANDARD, OracleDataType.INTEGER, OracleDataType.INTEGER),
   XMLDATA("xmldata", PseudoColumnGroup.STANDARD, OracleDataType.VARCHAR2, OracleDataType.XMLTYPE),
   CONNECT_BY_ISCYCLE("connect_by_iscycle", PseudoColumnGroup.HIERARCHICAL, OracleDataType.SMALLINT, OracleDataType.SMALLINT),
   CONNECT_BY_ISLEAF("connect_by_isleaf", PseudoColumnGroup.HIERARCHICAL, OracleDataType.SMALLINT, OracleDataType.SMALLINT),
   LEVEL("level", PseudoColumnGroup.HIERARCHICAL, OracleDataType.INTEGER, OracleDataType.INTEGER),
   CURRVAL("currval", PseudoColumnGroup.SEQUENCE, OracleDataType.INTEGER, OracleDataType.INTEGER),
   NEXTVAL("nextval", PseudoColumnGroup.SEQUENCE, OracleDataType.INTEGER, OracleDataType.INTEGER),
   VERSIONS_STARTSCN("versions_startscn", PseudoColumnGroup.VERSION, OracleDataType.DECIMAL, OracleDataType.DECIMAL),
   VERSIONS_STARTTIME("versions_starttime", PseudoColumnGroup.VERSION, OracleDataType.TIMESTAMP, OracleDataType.TIMESTAMP),
   VERSIONS_ENDSCN("versions_endscn", PseudoColumnGroup.VERSION, OracleDataType.DECIMAL, OracleDataType.DECIMAL),
   VERSIONS_ENDTIME("versions_endtime", PseudoColumnGroup.VERSION, OracleDataType.TIMESTAMP, OracleDataType.TIMESTAMP),
   VERSIONS_XID("versions_xid", PseudoColumnGroup.VERSION, OracleDataType.VARCHAR2, OracleDataType.VARCHAR2),
   VERSIONS_OPERATION("versions_operation", PseudoColumnGroup.VERSION, OracleDataType.VARCHAR2, OracleDataType.VARCHAR2);

   private final String lower;
   private final String upper;
   private final PseudoColumnGroup group;
   private final OracleDataType type;
   private final OracleDataType real;
   private final TableColumn column;
   public static final Map lowerMap = new LinkedHashMap();
   public static final Map upperMap = new LinkedHashMap();

   private PseudoColumn(String lower, PseudoColumnGroup group, OracleDataType type, OracleDataType real) {
      this.lower = lower;
      this.upper = lower.toUpperCase();
      this.group = group;
      this.type = type;
      this.real = real;
      this.column = new TableColumn();
      this.column.setId(-1L);
      this.column.setName(this.upper);
      this.column.setType(type.name());
      this.column.setLength(type.length);
      this.column.setPrecision(type.precision);
      this.column.setScale(type.scale);
      this.column.setScale(0L);
      this.column.setMode(ColumnMode.VIRTUAL);
      this.column.variety();
   }

   public String getLower() {
      return this.lower;
   }

   public String getUpper() {
      return this.upper;
   }

   public PseudoColumnGroup getGroup() {
      return this.group;
   }

   public OracleDataType getType() {
      return this.type;
   }

   public TableColumn getColumn() {
      return this.column;
   }

   public static final PseudoColumn obtainPseudoColumnByName(String name) {
      if (!ROWID.upper.equals(name) && !ROWID.lower.equals(name)) {
         PseudoColumn pseudoColumn = null;
         if (name != null) {
            pseudoColumn = obtainPseudoColumnByUpper(name);
            if (pseudoColumn == null) {
               pseudoColumn = obtainPseudoColumnByLower(name);
            }

            if (pseudoColumn == null) {
               pseudoColumn = obtainPseudoColumnByUpper(name.toUpperCase());
            }
         }

         return pseudoColumn;
      } else {
         return ROWID;
      }
   }

   public static final PseudoColumn obtainPseudoColumnByLower(String name) {
      return name == null ? null : (PseudoColumn)lowerMap.get(name.toLowerCase());
   }

   public static final PseudoColumn obtainPseudoColumnByUpper(String name) {
      return name == null ? null : (PseudoColumn)upperMap.get(name.toLowerCase());
   }

   // $FF: synthetic method
   private static PseudoColumn[] $values() {
      return new PseudoColumn[]{COLUMN_VALUE, OBJECT_ID, OBJECT_VALUE, ORA_ROWSCN, ROWID, ROWNUM, XMLDATA, CONNECT_BY_ISCYCLE, CONNECT_BY_ISLEAF, LEVEL, CURRVAL, NEXTVAL, VERSIONS_STARTSCN, VERSIONS_STARTTIME, VERSIONS_ENDSCN, VERSIONS_ENDTIME, VERSIONS_XID, VERSIONS_OPERATION};
   }

   static {
      PseudoColumn[] var0 = values();
      int var1 = var0.length;

      for(int var2 = 0; var2 < var1; ++var2) {
         PseudoColumn pseudocolumn = var0[var2];
         lowerMap.put(pseudocolumn.lower, pseudocolumn);
         upperMap.put(pseudocolumn.upper, pseudocolumn);
      }

   }
}

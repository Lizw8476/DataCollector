package com.streamsets.pipeline.stage.kinetica.util;

import com.gpudb.GPUdb;
import com.gpudb.GPUdbException;
import com.gpudb.Type;
import com.gpudb.protocol.ShowTableResponse;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class KineticaTableUtils {
   private static final String STRING_TYPE_NAME = "string";
   private static final String LONG_TYPE_NAME = "long";
   private static final String INTEGER_TYPE_NAME = "int";
   private static final String FLOAT_TYPE_NAME = "float";
   private static final String DOUBLE_TYPE_NAME = "double";
   private static final String BYTES_TYPE_NAME = "bytes";
   private static final Logger LOG = LoggerFactory.getLogger(KineticaTableUtils.class);
   ShowTableResponse showTableResponse = null;
   List tableDescription = null;
   private boolean replicated = false;
   private Type type = null;
   private String tableName;

   public KineticaTableUtils(GPUdb gpudb, String tableName) throws GPUdbException {
      this.tableName = tableName;
      this.showTableResponse = gpudb.showTable(tableName, null);
      this.tableDescription = this.getTableDescription();
      this.validateTableAcceptsInserts();
      this.type = this.getTypeForTable();
      this.replicated = this.getIsReplicated();
      if (this.replicated) {
         LOG.info("Table " + tableName + " is replicated");
      } else {
         LOG.info("Table " + tableName + " is not replicated");
      }

   }

   public boolean isReplicated() {
      return this.replicated;
   }

   public Type getType() {
      return this.type;
   }

   private List getTableDescription() throws GPUdbException {
      List descriptions = this.showTableResponse.getTableDescriptions();
      if (descriptions != null && descriptions.size() == 1) {
         return (List)descriptions.get(0);
      } else {
         throw new GPUdbException("Error getting description for table " + this.tableName);
      }
   }

   private void validateTableAcceptsInserts() throws GPUdbException {
      Iterator var1 = this.tableDescription.iterator();

      String s;
      do {
         if (!var1.hasNext()) {
            return;
         }

         s = (String)var1.next();
         if (s.equalsIgnoreCase("COLLECTION")) {
            throw new GPUdbException("Error: table " + this.tableName + " is a Collection");
         }

         if (s.equalsIgnoreCase("VIEW")) {
            throw new GPUdbException("Error: table " + this.tableName + " is a View");
         }

         if (s.equalsIgnoreCase("JOIN")) {
            throw new GPUdbException("Error: table " + this.tableName + " is a Join Table");
         }
      } while(!s.equalsIgnoreCase("RESULT_TABLE"));

      throw new GPUdbException("Error: table " + this.tableName + " is a Result Table");
   }

   private boolean getIsReplicated() {
      Iterator var1 = this.tableDescription.iterator();

      String s;
      do {
         if (!var1.hasNext()) {
            return false;
         }

         s = (String)var1.next();
      } while(!s.equalsIgnoreCase("REPLICATED"));

      return true;
   }

   private Type getTypeForTable() throws GPUdbException {
      List columns = new ArrayList();
      JSONObject schema = this.getTableSchema(this.tableName, this.showTableResponse);
      Map columnPropeties = this.getColumnProperties(this.tableName, this.showTableResponse);
      JSONArray fields = schema.getJSONArray("fields");

      for(int i = 0; i < fields.length(); ++i) {
         JSONObject field = fields.getJSONObject(i);
         String columnName = field.getString("name");
         Class columnType = this.getColumnType(field);
         List columnProps = (List)columnPropeties.get(columnName);
         if (!columnProps.contains("nullable") && this.typeIsNullable(field)) {
            columnProps.add("nullable");
         }

         Type.Column column = new Type.Column(columnName, columnType, columnProps);
         columns.add(column);
         LOG.debug("Adding column name: " + columnName + " type: " + columnType.toString() + " props: " + columnProps.toString());
      }

      return new Type(columns);
   }

   private Class getColumnType(JSONObject field) throws GPUdbException {
      Class columnType = null;
      if (field.get("type") instanceof JSONArray) {
         JSONArray columnTypes = field.getJSONArray("type");

         for(int j = 0; j < columnTypes.length(); ++j) {
            String ct = (String)columnTypes.get(j);
            if (!ct.equals("null")) {
               columnType = this.getClassForType(ct);
               break;
            }
         }
      } else {
         columnType = this.getClassForType(field.getString("type"));
      }

      if (columnType == null) {
         throw new GPUdbException("Error getting column type for field: " + field.toString());
      } else {
         return columnType;
      }
   }

   private boolean typeIsNullable(JSONObject field) throws GPUdbException {
      if (field.get("type") instanceof JSONArray) {
         JSONArray columnTypes = field.getJSONArray("type");

         for(int j = 0; j < columnTypes.length(); ++j) {
            String ct = (String)columnTypes.get(j);
            if (ct.equals("null")) {
               return true;
            }
         }
      }

      return false;
   }

   private JSONObject getTableSchema(String tableName, ShowTableResponse showTableResponse) throws GPUdbException {
      List schemas = showTableResponse.getTypeSchemas();
      if (schemas != null && schemas.size() == 1) {
         return new JSONObject((String)schemas.get(0));
      } else {
         throw new GPUdbException("Error getting schema for table " + tableName);
      }
   }

   private Map getColumnProperties(String tableName, ShowTableResponse showTableResponse) throws GPUdbException {
      List columnPropertiesList = showTableResponse.getProperties();
      if (columnPropertiesList != null && columnPropertiesList.size() == 1) {
         return (Map)columnPropertiesList.get(0);
      } else {
         throw new GPUdbException("Error getting properties for table " + tableName);
      }
   }

   private Class getClassForType(String typeName) throws GPUdbException {
      typeName = typeName.replace(" ", "");
      if (typeName.equalsIgnoreCase("string")) {
         return String.class;
      } else if (typeName.equalsIgnoreCase("long")) {
         return Long.class;
      } else if (typeName.equalsIgnoreCase("int")) {
         return Integer.class;
      } else if (typeName.equalsIgnoreCase("float")) {
         return Float.class;
      } else if (typeName.equalsIgnoreCase("double")) {
         return Double.class;
      } else if (typeName.equalsIgnoreCase("bytes")) {
         return ByteBuffer.class;
      } else {
         throw new GPUdbException("Error: unknown type '" + typeName + "' in table schema");
      }
   }
}

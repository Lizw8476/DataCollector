package com.streamsets.datacollector.runner.explorer.tabular;

import com.google.common.base.Preconditions;
import com.streamsets.systemexplorer.api.ExplorerSchema;
import org.jooq.ResultOrRows;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

public class ExplorerSchemaSql {
   private final List columnElementNames;
   private final List additionalColumnAttributeElementNames;
   private final Map additionalNameToColumnMap;

   public ExplorerSchemaSql(ExplorerSchema def) {
      Preconditions.checkNotNull(def, "def");
      List<ExplorerSchema.Element> columnElements = this.getSchemaElements(def.getRoot());
      Map<String, ExplorerSchema.Element> additionalNameToElementMap = this.getAdditionalNameToElement(columnElements);
      this.columnElementNames = (List)columnElements.stream().map(ExplorerSchema.Element::getName).collect(Collectors.toList());
      this.additionalNameToColumnMap = (Map)additionalNameToElementMap.entrySet().stream().collect(Collectors.toMap((e) -> {
         return (String)e.getKey();
      }, (e) -> {
         return ((ExplorerSchema.Element)e.getValue()).getName();
      }));
      this.additionalColumnAttributeElementNames = new ArrayList();
   }

   private List<ExplorerSchema.Element> getSchemaElements(ExplorerSchema.Element element) {
      List elements = new ArrayList();
      if (!element.getName().isEmpty()) {
         elements.add(element);
      }

      element.asSet().ifPresent((a) -> {
         a.getElements().forEach((e) -> {
            elements.addAll(this.getSchemaElements(e));
         });
      });
      return elements;
   }

   private Map<String, ExplorerSchema.Element> getAdditionalNameToElement(List elements) {
      Map additionalNameToElementMap = new HashMap();
      Map elementsMap = (Map)elements.stream().collect(Collectors.toMap(ExplorerSchema.Element::getName, (e) -> {
         return e;
      }));
      Iterator var4 = elements.iterator();

      while(var4.hasNext()) {
         ExplorerSchema.Element element = (ExplorerSchema.Element)var4.next();
         Set additionalNames = element.getAdditionalNamesIcons().keySet();
         if (!additionalNames.isEmpty()) {
            additionalNames.forEach((additionalName) -> {
               additionalNameToElementMap.put(additionalName, element);
            });
         }
      }

      return additionalNameToElementMap;
   }

   public List getElements() {
      return this.columnElementNames;
   }

   public String getTable() {
      return toSqlIdentifier("cache");
   }

   public String getTableMetadata() {
      return toSqlIdentifier("cache_additional_data");
   }

   public static List toSqlColumnsInterlacingTypeColumns(List<String> elements) {
      return (List)elements.stream().flatMap((e) -> {
         return Stream.of(e, e + "_type");
      }).map(ExplorerSchemaSql::toSqlIdentifier).collect(Collectors.toList());
   }

   public List getColumns() {
      return toSqlColumnsInterlacingTypeColumns(this.getElements());
   }

   public String getCreateTableSql() {
      return "create table " + this.getTable() + " ( ID int NOT NULL AUTO_INCREMENT PRIMARY KEY, " + (String)this.getColumns().stream().map((c) -> {
         return c + " varchar";
      }).collect(Collectors.joining(", ")) + " )";
   }

   public String getCreateMetadataTableSql() {
      return "create table " + this.getTableMetadata() + " ( CACHE_ID int NOT NULL," + (String)this.additionalColumnAttributeElementNames.stream().map((c) -> {
         return c + " varchar";
      }).collect(Collectors.joining(", ")) + " FOREIGN KEY (CACHE_ID) REFERENCES " + this.getTable() + "(ID) ON DELETE CASCADE)";
   }

   public String getInsertSql() {
      return "insert into " + this.getTable() + " values ( default, " + (String)this.getColumns().stream().map((c) -> {
         return "?";
      }).collect(Collectors.joining(", ")) + " )";
   }

   public String getInsertMetadataSql() {
      return "insert into " + this.getTableMetadata() + " values ( ?" + (this.additionalColumnAttributeElementNames.isEmpty() ? "" : ", ") + (String)this.additionalColumnAttributeElementNames.stream().map((c) -> {
         return "?";
      }).collect(Collectors.joining(", ")) + " )";
   }

   String getColumnElement(String element) {
      return (String)this.additionalNameToColumnMap.getOrDefault(element, element);
   }

   int[] getResultIdxToInsIdxMapping(String[] resultElements) {
      Stream var10000 = IntStream.range(0, this.columnElementNames.size()).boxed();
      List var10001 = this.columnElementNames;
      Objects.requireNonNull(var10001);
      Map colsNameIdxMap = (Map)var10000.collect(Collectors.toMap(var10001::get, (i) -> {
         return i;
      }));
      Map resNameIdxMap = (Map)IntStream.range(0, resultElements.length).boxed().collect(Collectors.toMap((i) -> {
         return resultElements[i];
      }, (i) -> {
         return i;
      }));
      int[] resToTableMapping = new int[resultElements.length];

      Map.Entry resNameIdx;
      for(Iterator var5 = resNameIdxMap.entrySet().iterator(); var5.hasNext(); resToTableMapping[(Integer)resNameIdx.getValue()] = (Integer)colsNameIdxMap.get(this.getColumnElement((String)resNameIdx.getKey()))) {
         resNameIdx = (Map.Entry)var5.next();
      }

      return resToTableMapping;
   }

   String[] convertResultRowToInsertRow(int cols, int[] resToInsMapping, String[] resElements, String[] resRow) {
      String[] insRow = new String[cols * 2];

      for(int i = 0; i < resRow.length; ++i) {
         if (resRow[i] != null) {
            insRow[resToInsMapping[i] * 2] = resRow[i];
            insRow[resToInsMapping[i] * 2 + 1] = resElements[i];
         }
      }

      return insRow;
   }

   public Function<String[], String[]> getResultToInsertConverter(String[] resultColumNames) {
      int[] resToInsMapping = this.getResultIdxToInsIdxMapping(resultColumNames);
      return (resRow) -> {
         return this.convertResultRowToInsertRow(this.getElements().size(), resToInsMapping, resultColumNames, resRow);
      };
   }

   public static String toSqlIdentifier(String element) {
      return element.toUpperCase() + "_";
   }
}

package com.streamsets.pipeline.lib.jdbc.multithread.util;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.base.Joiner;
import com.google.common.base.Splitter;
import com.google.common.base.Strings;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableSet;
import com.google.common.collect.Sets;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.lib.jdbc.JdbcInitErrors;
import com.streamsets.pipeline.lib.jdbc.multithread.TableContext;
import com.streamsets.pipeline.lib.jdbc.multithread.TableContextUtil;
import com.streamsets.pipeline.lib.jdbc.multithread.TableRuntimeContext;
import com.streamsets.pipeline.stage.origin.jdbc.table.TableJdbcELEvalContext;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.tuple.Pair;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class OffsetQueryUtil {
   private static final Logger LOG = LoggerFactory.getLogger(OffsetQueryUtil.class);
   private static final Joiner COMMA_SPACE_JOINER = Joiner.on(", ");
   private static final Joiner OR_JOINER = Joiner.on(" or ");
   private static final Joiner AND_JOINER = Joiner.on(" and ");
   private static final String TABLE_QUERY_SELECT = "select * from %s";
   private static final String COLUMN_GREATER_THAN_VALUE = "%s > %s";
   private static final String COLUMN_GREATER_THAN_OR_EQUALS_VALUE = "%s >= %s";
   private static final String COLUMN_EQUALS_VALUE = "%s = %s";
   private static final String COLUMN_LESS_THAN_VALUE = "%s < %s";
   private static final String CONDITION_FORMAT = "( %s )";
   private static final String AND_CONDITION_FORMAT = "( %s AND %s )";
   private static final String WHERE_CLAUSE = " WHERE %s ";
   private static final String ORDER_BY_CLAUSE = " ORDER by %s ";
   private static final String PREPARED_STATEMENT_POSITIONAL_PARAMETER = "?";
   public static final String OFFSET_COLUMN_SEPARATOR = "::";
   private static final String OFFSET_COLUMN_SEPARATOR_ESCAPE = "__";
   private static final String OFFSET_COLUMN_SEPARATOR_ESCAPE_REPLACEMENT = "___";
   private static final String OFFSET_COLUMN_SEPARATOR_REPLACEMENT = "__:";
   private static final Joiner OFFSET_COLUMN_JOINER = Joiner.on("::");
   private static final Splitter OFFSET_COLUMN_SPLITTER = Splitter.on("::");
   private static final String OFFSET_KEY_COLUMN_SEPARATOR = ",";
   public static final String OFFSET_KEY_COLUMN_NAME_VALUE_SEPARATOR = "=";
   public static final String OFFSET_KEY_SEPARATOR = ";;;";
   private static final String OFFSET_COLUMN_NAME_VALUE = "%s=%s";
   public static final String QUOTED_NAME = "%s%s%s";
   public static final Set UNSUPPORTED_OFFSET_SQL_TYPES = ImmutableSet.of(2004, -2, -3, -4, 2003, 70, new Integer[]{2001, 2000, 0, 1111, 2006, 2009, 2002});
   public static final Map SQL_TYPE_TO_FIELD_TYPE;

   private OffsetQueryUtil() {
   }

   public static String buildBaseTableQuery(TableRuntimeContext tableRuntimeContext, String quoteChar) throws ELEvalException {
      TableContext tableContext = tableRuntimeContext.getSourceTableContext();
      return String.format("select * from %s", TableContextUtil.getQuotedQualifiedTableName(tableContext.getSchema(), tableContext.getTableName(), quoteChar));
   }

   public static Pair buildAndReturnQueryAndParamValToSet(TableRuntimeContext tableRuntimeContext, String lastOffset, String quoteChar, TableJdbcELEvalContext tableJdbcELEvalContext) throws ELEvalException {
      TableContext tableContext = tableRuntimeContext.getSourceTableContext();
      StringBuilder queryBuilder = new StringBuilder();
      List paramValueToSet = new ArrayList();
      queryBuilder.append(buildBaseTableQuery(tableRuntimeContext, quoteChar));
      Map storedTableToOffset = getColumnsToOffsetMapFromOffsetFormat(lastOffset);
      boolean noStoredOffsets = storedTableToOffset.isEmpty();
      OffsetComparison minComparison = OffsetQueryUtil.OffsetComparison.GREATER_THAN;
      Map offset = null;
      if (noStoredOffsets) {
         offset = tableRuntimeContext.getPartitionOffsetStart();
         if (tableRuntimeContext.isPartitioned()) {
            minComparison = OffsetQueryUtil.OffsetComparison.GREATER_THAN_OR_EQUALS;
         }
      } else {
         offset = storedTableToOffset;
      }

      Map maxOffsets = new HashMap();
      if (tableRuntimeContext.isPartitioned()) {
         maxOffsets.putAll(tableRuntimeContext.getPartitionOffsetEnd());
      }

      List finalAndConditions = new ArrayList();
      if (offset != null && !offset.isEmpty()) {
         List finalOrConditions = new ArrayList();
         List preconditions = new ArrayList();
         List preconditionParamVals = new ArrayList();
         Iterator var16 = tableContext.getOffsetColumns().iterator();

         while(var16.hasNext()) {
            String partitionColumn = (String)var16.next();
            int partitionSqlType = tableContext.getOffsetColumnType(partitionColumn);
            String partitionOffset = (String)offset.get(partitionColumn);
            String thisPartitionColumnMax = null;
            boolean hasMaxOffset = false;
            String thisPartitionColumnMin;
            if (maxOffsets.containsKey(partitionColumn)) {
               thisPartitionColumnMin = (String)maxOffsets.get(partitionColumn);
               if (!Strings.isNullOrEmpty(thisPartitionColumnMin)) {
                  Pair paramValForCurrentOffsetColumnMax = Pair.of(partitionSqlType, thisPartitionColumnMin);
                  paramValueToSet.add(paramValForCurrentOffsetColumnMax);
                  thisPartitionColumnMax = getConditionForPartitionColumn(partitionColumn, OffsetQueryUtil.OffsetComparison.LESS_THAN, preconditions, quoteChar);
                  hasMaxOffset = true;
               }
            }

            thisPartitionColumnMin = getConditionForPartitionColumn(partitionColumn, minComparison, preconditions, quoteChar);
            String conditionForThisPartitionColumn;
            if (hasMaxOffset) {
               conditionForThisPartitionColumn = String.format("( %s AND %s )", thisPartitionColumnMax, thisPartitionColumnMin);
            } else {
               conditionForThisPartitionColumn = String.format("( %s )", thisPartitionColumnMin);
            }

            paramValueToSet.addAll(new ArrayList(preconditionParamVals));
            Pair paramValForCurrentOffsetColumn = Pair.of(partitionSqlType, partitionOffset);
            paramValueToSet.add(paramValForCurrentOffsetColumn);
            finalOrConditions.add(conditionForThisPartitionColumn);
            preconditions.add(getConditionForPartitionColumn(partitionColumn, OffsetQueryUtil.OffsetComparison.EQUALS, Collections.emptyList(), quoteChar));
            preconditionParamVals.add(paramValForCurrentOffsetColumn);
         }

         finalAndConditions.add(String.format("( %s )", OR_JOINER.join(finalOrConditions)));
      }

      if (!StringUtils.isEmpty(tableContext.getExtraOffsetColumnConditions())) {
         String condition = tableJdbcELEvalContext.evaluateAsString("extraOffsetColumnConditions", tableContext.getExtraOffsetColumnConditions());
         finalAndConditions.add(String.format("( %s )", condition));
      }

      if (!finalAndConditions.isEmpty()) {
         queryBuilder.append(String.format(" WHERE %s ", AND_JOINER.join(finalAndConditions)));
      }

      String quoteCharRight = quoteChar.equals("[") ? "]" : quoteChar;
      Collection quotedOffsetColumns = (Collection)tableContext.getOffsetColumns().stream().map((offsetCol) -> {
         return String.format("%s%s%s", quoteChar, offsetCol, quoteCharRight);
      }).collect(Collectors.toList());
      queryBuilder.append(String.format(" ORDER by %s ", COMMA_SPACE_JOINER.join(quotedOffsetColumns)));
      return Pair.of(queryBuilder.toString(), paramValueToSet);
   }

   private static String getConditionForPartitionColumn(String partitionColumn, OffsetComparison comparison, List preconditions, String quoteChar) {
      String conditionTemplate = comparison.getQueryCondition();
      List finalConditions = new ArrayList(preconditions);
      String quoteCharRight = quoteChar.equals("[") ? "]" : quoteChar;
      finalConditions.add(String.format(conditionTemplate, String.format("%s%s%s", quoteChar, partitionColumn, quoteCharRight), "?"));
      return AND_JOINER.join(finalConditions);
   }

   public static Map getColumnsToOffsetMapFromOffsetFormat(String lastOffset) {
      Map offsetColumnsToOffsetMap = new HashMap();
      if (StringUtils.isNotBlank(lastOffset)) {
         Iterator offsetColumnsAndOffsetIterator = OFFSET_COLUMN_SPLITTER.split(lastOffset).iterator();

         while(offsetColumnsAndOffsetIterator.hasNext()) {
            String offsetColumnAndOffset = unescapeOffsetValue((String)offsetColumnsAndOffsetIterator.next());
            String[] offsetColumnOffsetSplit = offsetColumnAndOffset.split("=", 2);
            String offsetColumn = offsetColumnOffsetSplit[0];
            String offset = offsetColumnOffsetSplit[1];
            offsetColumnsToOffsetMap.put(offsetColumn, offset);
         }
      }

      return offsetColumnsToOffsetMap;
   }

   @VisibleForTesting
   static String escapeOffsetValue(String offset) {
      return offset.replaceAll("__", "___").replaceAll("::", "__:");
   }

   @VisibleForTesting
   static String unescapeOffsetValue(String offset) {
      return offset.replaceAll("__:", "::").replaceAll("___", "__");
   }

   public static String getOffsetFormat(Map columnsToOffsets) {
      List offsetColumnFormat = new ArrayList();
      if (columnsToOffsets != null) {
         columnsToOffsets.forEach((col, off) -> {
            offsetColumnFormat.add(escapeOffsetValue(String.format("%s=%s", col, off)));
         });
      }

      return OFFSET_COLUMN_JOINER.join(offsetColumnFormat);
   }

   public static Map getOffsetsFromColumns(TableRuntimeContext tableContext, Map fields) throws StageException {
      Map offsets = new HashMap();

      String offsetColumn;
      String value;
      for(Iterator var3 = tableContext.getSourceTableContext().getOffsetColumns().iterator(); var3.hasNext(); offsets.put(offsetColumn, value)) {
         offsetColumn = (String)var3.next();
         Field field = (Field)fields.get(offsetColumn);
         if (field.getValue() == null) {
            LOG.error(ErrorLogFormatter.formatError(JdbcInitErrors.JDBC_INIT_16, new Object[0]));
            throw new StageException(JdbcInitErrors.JDBC_INIT_16, new Object[0]);
         }

         if (field.getType().isOneOf(new Field.Type[]{Type.DATE, Type.TIME})) {
            value = String.valueOf(field.getValueAsDatetime().getTime());
         } else if (field.getType() != Type.DATETIME) {
            if (field.getType() == Type.ZONED_DATETIME) {
               value = field.getValueAsZonedDateTime().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME);
            } else {
               value = field.getValueAsString();
            }
         } else {
            String nanosAttr = field.getAttribute("nanoSeconds");
            int nanos;
            if (StringUtils.isNotBlank(nanosAttr) && StringUtils.isNumeric(nanosAttr)) {
               nanos = Integer.parseInt(nanosAttr);
            } else {
               nanos = 0;
            }

            value = TableContextUtil.getOffsetValueForTimestampParts(field.getValueAsDatetime().getTime(), nanos);
         }
      }

      return offsets;
   }

   public static String getSourceKeyOffsetsRepresentation(Map offsets) {
      if (offsets != null && offsets.size() != 0) {
         StringBuilder sb = new StringBuilder();
         Iterator var2 = offsets.entrySet().iterator();

         while(var2.hasNext()) {
            Map.Entry entry = (Map.Entry)var2.next();
            if (sb.length() > 0) {
               sb.append(",");
            }

            sb.append((String)entry.getKey());
            sb.append("=");
            sb.append((String)entry.getValue());
         }

         return sb.toString();
      } else {
         return "";
      }
   }

   public static Map getOffsetsFromSourceKeyRepresentation(String offsets) {
      Map offsetMap = new HashMap();
      if (StringUtils.isNotBlank(offsets)) {
         String[] var2 = StringUtils.splitByWholeSeparator(offsets, ",");
         int var3 = var2.length;

         for(int var4 = 0; var4 < var3; ++var4) {
            String col = var2[var4];
            String[] parts = StringUtils.splitByWholeSeparator(col, "=", 2);
            if (parts.length != 2) {
               throw new IllegalArgumentException(String.format("Invalid column offset of \"%s\" seen.  Expected colName%svalue.  Full offsets representation: %s", col, "=", offsets));
            }

            offsetMap.put(parts[0], parts[1]);
         }
      }

      return offsetMap;
   }

   public static void validateV1Offset(Map allTableContexts, Map offsets) throws StageException {
      Iterator var2 = offsets.entrySet().iterator();

      while(var2.hasNext()) {
         Map.Entry tableAndOffsetEntry = (Map.Entry)var2.next();
         TableContext tableContext = (TableContext)allTableContexts.get(tableAndOffsetEntry.getKey());
         if (tableContext != null) {
            try {
               validateStoredAndSpecifiedOffset(tableContext, (String)tableAndOffsetEntry.getValue());
            } catch (StageException var6) {
               LOG.error("Error when validating stored offset with configuration", var6);
               throw var6;
            }
         }
      }

   }

   public static Map validateStoredAndSpecifiedOffset(TableContext tableContext, String offset) throws StageException {
      Set expectedColumns = Sets.newHashSet(tableContext.getOffsetColumns());
      Map actualOffsets = getColumnsToOffsetMapFromOffsetFormat(offset);
      if (actualOffsets.size() == 0) {
         return actualOffsets;
      } else {
         Set actualColumns = actualOffsets.keySet();
         Set expectedSetDifference = Sets.difference(expectedColumns, actualColumns);
         Set actualSetDifference = Sets.difference(actualColumns, expectedColumns);
         if (expectedSetDifference.size() <= 0 && actualSetDifference.size() <= 0) {
            return actualOffsets;
         } else {
            String formattedActualCols = COMMA_SPACE_JOINER.join(actualColumns);
            String formattedExpectedCols = COMMA_SPACE_JOINER.join(expectedColumns);
            LOG.error(ErrorLogFormatter.formatError(JdbcInitErrors.JDBC_INIT_24, new Object[]{tableContext.getQualifiedName(), formattedActualCols, formattedExpectedCols}));
            throw new StageException(JdbcInitErrors.JDBC_INIT_24, new Object[]{tableContext.getQualifiedName(), formattedActualCols, formattedExpectedCols});
         }
      }
   }

   static {
      SQL_TYPE_TO_FIELD_TYPE = ImmutableMap.builder().put(-7, Type.BYTE).put(16, Type.BYTE).put(1, Type.STRING).put(12, Type.STRING).put(-15, Type.STRING).put(-9, Type.STRING).put(-16, Type.STRING).put(-1, Type.STRING).put(92, Type.TIME).put(91, Type.DATE).put(93, Type.DATETIME).put(4, Type.INTEGER).put(5, Type.SHORT).put(-6, Type.SHORT).put(-5, Type.LONG).put(6, Type.FLOAT).put(7, Type.FLOAT).put(8, Type.DOUBLE).put(3, Type.DECIMAL).put(2, Type.DECIMAL).build();
   }

   private static enum OffsetComparison {
      GREATER_THAN("%s > %s"),
      GREATER_THAN_OR_EQUALS("%s >= %s"),
      EQUALS("%s = %s"),
      LESS_THAN("%s < %s");

      private final String queryCondition;

      private OffsetComparison(String queryCondition) {
         this.queryCondition = queryCondition;
      }

      String getQueryCondition() {
         return this.queryCondition;
      }

      // $FF: synthetic method
      private static OffsetComparison[] $values() {
         return new OffsetComparison[]{GREATER_THAN, GREATER_THAN_OR_EQUALS, EQUALS, LESS_THAN};
      }
   }
}

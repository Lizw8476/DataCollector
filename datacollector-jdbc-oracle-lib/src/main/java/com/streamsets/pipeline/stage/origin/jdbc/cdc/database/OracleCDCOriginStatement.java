package com.streamsets.pipeline.stage.origin.jdbc.cdc.database;

import com.streamsets.pipeline.lib.properties.PropertiesBackedEnum;
import java.util.Properties;

public enum OracleCDCOriginStatement implements PropertiesBackedEnum {
   SetSessionContainer("SetSessionContainer"),
   SetSessionTimeZone("SetSessionTimeZone"),
   SetSessionTimeFormat("SetSessionTimeFormat"),
   SetSessionZonedTimeFormat("SetSessionZonedTimeFormat"),
   SetSessionDateFormat("SetSessionDateFormat"),
   SetSessionTimestampFormat("SetSessionTimestampFormat"),
   SetSessionZonedTimestampFormat("SetSessionZonedTimestampFormat"),
   SetSessionNumericFormat("SetSessionNumericFormat"),
   SelectCurrentInstance("SelectCurrentInstance"),
   SelectAllInstances("selectAllInstances"),
   SelectCurrentContainer("SelectCurrentContainer"),
   GetTimeZoneFileVersion("GetTimeZoneFileVersion"),
   GetCurrentDatabaseState("GetCurrentDatabaseState"),
   GetPrimaryLatency("GetPrimaryLatency"),
   GetPrimaryInstanceLatency("GetPrimaryInstanceLatency"),
   GetStandbyLatency("GetStandbyLatency"),
   GetStandbyInstanceLatency("GetStandbyInstanceLatency"),
   GetCurrentTimeZone("GetCurrentTimeZone"),
   GetCurrentIncarnation("GetCurrentIncarnation"),
   GetCurrentInstant("GetCurrentInstant"),
   GetCurrentInstantPrecise("GetCurrentInstantPrecise"),
   GetCurrentSystemChange("GetCurrentSystemChange"),
   GetChangeFromInstant("GetChangeFromInstant"),
   GetInstantFromChange("GetInstantFromChange"),
   SelectDictionaryColumnsUnfiltered("SelectDictionaryColumnsUnfiltered"),
   SelectDictionaryColumnsFiltered("SelectDictionaryColumnsFiltered"),
   SelectDictionaryPrimaryKeyColumnsUnfiltered("SelectDictionaryPrimaryKeyColumnsUnfiltered"),
   SelectDictionaryPrimaryKeyColumnsFiltered("SelectDictionaryPrimaryKeyColumnsFiltered"),
   SelectTablesUnfiltered("SelectTablesUnfiltered"),
   SelectTablesFiltered("SelectTablesFiltered"),
   SelectTableColumns("SelectTableColumns"),
   SelectTablePrimaryKeyColumns("SelectTablePrimaryKeyColumns"),
   SelectTablePartitionsUnfiltered("SelectTablePartitionsUnfiltered"),
   SelectTablePartitionsFiltered("SelectTablePartitionsFiltered"),
   SelectTableSubPartitionsUnfiltered("SelectTableSubPartitionsUnfiltered"),
   SelectTableSubPartitionsFiltered("SelectTableSubPartitionsFiltered"),
   SelectAllOnlineRedoLogs("SelectAllOnlineRedoLogs"),
   SelectOnlineRedoLogs("SelectOnlineRedoLogs"),
   SelectStandbyRedoLogs("SelectStandbyRedoLogs"),
   SelectArchivedRedoLogs("SelectArchivedRedoLogs"),
   SelectFullOnlineRedoLogs("SelectFullOnlineRedoLogs"),
   SelectFullOnlineRedoLogFiles("SelectFullOnlineRedoLogFiles"),
   SelectFullArchivedRedoLogs("SelectFullArchivedRedoLogs"),
   CallLogMinerNewLogFile("CallLogMinerNewLogFile"),
   CallLogMinerAddLogFile("CallLogMinerAddLogFile"),
   CallStartLogMiner("CallStartLogMiner"),
   CallEndLogMiner("CallEndLogMiner"),
   SelectLogMinerParameters("SelectLogMinerParameters"),
   SelectLogMinerLogs("SelectLogMinerLogs"),
   SelectLogMinerContent("SelectLogMinerContent"),
   SelectLogMinerContentNoTable("SelectLogMinerContentNoTable"),
   SelectAllFromTable("SelectAllFromTable"),
   SelectLargeObjectColumnObjectId("SelectLargeObjectColumnObjectId");

   private static final String ANY_WHITESPACE_CHARACTER = "\\s+";
   private static final String ONE_SPACE_CHARACTER = " ";
   private static final Properties properties = new Properties();
   private final String property;
   private String value;

   public String statement() {
      return this.value();
   }

   private OracleCDCOriginStatement(String property) {
      this.property = property;
   }

   public Properties getProperties() {
      return properties;
   }

   public String getKey() {
      return this.property;
   }

   public void setKey(String key) {
   }

   public String getValue() {
      return this.value;
   }

   public void setValue(String value) {
      this.value = value.replaceAll("\\s+", " ");
   }

   // $FF: synthetic method
   private static OracleCDCOriginStatement[] $values() {
      return new OracleCDCOriginStatement[]{SetSessionContainer, SetSessionTimeZone, SetSessionTimeFormat, SetSessionZonedTimeFormat, SetSessionDateFormat, SetSessionTimestampFormat, SetSessionZonedTimestampFormat, SetSessionNumericFormat, SelectCurrentInstance, SelectAllInstances, SelectCurrentContainer, GetTimeZoneFileVersion, GetCurrentDatabaseState, GetPrimaryLatency, GetPrimaryInstanceLatency, GetStandbyLatency, GetStandbyInstanceLatency, GetCurrentTimeZone, GetCurrentIncarnation, GetCurrentInstant, GetCurrentInstantPrecise, GetCurrentSystemChange, GetChangeFromInstant, GetInstantFromChange, SelectDictionaryColumnsUnfiltered, SelectDictionaryColumnsFiltered, SelectDictionaryPrimaryKeyColumnsUnfiltered, SelectDictionaryPrimaryKeyColumnsFiltered, SelectTablesUnfiltered, SelectTablesFiltered, SelectTableColumns, SelectTablePrimaryKeyColumns, SelectTablePartitionsUnfiltered, SelectTablePartitionsFiltered, SelectTableSubPartitionsUnfiltered, SelectTableSubPartitionsFiltered, SelectAllOnlineRedoLogs, SelectOnlineRedoLogs, SelectStandbyRedoLogs, SelectArchivedRedoLogs, SelectFullOnlineRedoLogs, SelectFullOnlineRedoLogFiles, SelectFullArchivedRedoLogs, CallLogMinerNewLogFile, CallLogMinerAddLogFile, CallStartLogMiner, CallEndLogMiner, SelectLogMinerParameters, SelectLogMinerLogs, SelectLogMinerContent, SelectLogMinerContentNoTable, SelectAllFromTable, SelectLargeObjectColumnObjectId};
   }

   public static enum SelectColumnObjectIdParameters {
      column_name,
      table_object;

      // $FF: synthetic method
      private static SelectColumnObjectIdParameters[] $values() {
         return new SelectColumnObjectIdParameters[]{column_name, table_object};
      }
   }

   public static enum SelectAllFromTableParameters {
      schema,
      table;

      // $FF: synthetic method
      private static SelectAllFromTableParameters[] $values() {
         return new SelectAllFromTableParameters[]{schema, table};
      }
   }

   public static enum SelectLogMinerContentParameters {
      container,
      other_operations,
      table_operations,
      clause,
      criteria;

      // $FF: synthetic method
      private static SelectLogMinerContentParameters[] $values() {
         return new SelectLogMinerContentParameters[]{container, other_operations, table_operations, clause, criteria};
      }
   }

   public static enum CallStartLogMinerParameters {
      arguments;

      // $FF: synthetic method
      private static CallStartLogMinerParameters[] $values() {
         return new CallStartLogMinerParameters[]{arguments};
      }
   }

   public static enum CallLogMinerAddLogFileParameters {
      file;

      // $FF: synthetic method
      private static CallLogMinerAddLogFileParameters[] $values() {
         return new CallLogMinerAddLogFileParameters[]{file};
      }
   }

   public static enum CallLogMinerNewLogFileParameters {
      file;

      // $FF: synthetic method
      private static CallLogMinerNewLogFileParameters[] $values() {
         return new CallLogMinerNewLogFileParameters[]{file};
      }
   }

   public static enum SelectArchivedRedoLogsParameters {
      start,
      stop;

      // $FF: synthetic method
      private static SelectArchivedRedoLogsParameters[] $values() {
         return new SelectArchivedRedoLogsParameters[]{start, stop};
      }
   }

   public static enum SelectStandbyRedoLogsParameters {
      start,
      stop;

      // $FF: synthetic method
      private static SelectStandbyRedoLogsParameters[] $values() {
         return new SelectStandbyRedoLogsParameters[]{start, stop};
      }
   }

   public static enum SelectOnlineRedoLogsParameters {
      start,
      stop;

      // $FF: synthetic method
      private static SelectOnlineRedoLogsParameters[] $values() {
         return new SelectOnlineRedoLogsParameters[]{start, stop};
      }
   }

   public static enum SelectAllOnlineRedoLogsParameters {
      start,
      stop;

      // $FF: synthetic method
      private static SelectAllOnlineRedoLogsParameters[] $values() {
         return new SelectAllOnlineRedoLogsParameters[]{start, stop};
      }
   }

   public static enum SelectTablePrimaryKeyColumnsParameters {
      owner,
      table;

      // $FF: synthetic method
      private static SelectTablePrimaryKeyColumnsParameters[] $values() {
         return new SelectTablePrimaryKeyColumnsParameters[]{owner, table};
      }
   }

   public static enum SelectTableColumnsParameters {
      owner,
      table;

      // $FF: synthetic method
      private static SelectTableColumnsParameters[] $values() {
         return new SelectTableColumnsParameters[]{owner, table};
      }
   }

   public static enum SelectTableSubPartitionsFilteredParameters {
      owner_inclusion,
      table_inclusion,
      owner_exclusion,
      table_exclusion,
      case_mode;

      // $FF: synthetic method
      private static SelectTableSubPartitionsFilteredParameters[] $values() {
         return new SelectTableSubPartitionsFilteredParameters[]{owner_inclusion, table_inclusion, owner_exclusion, table_exclusion, case_mode};
      }
   }

   public static enum SelectTablePartitionsFilteredParameters {
      owner_inclusion,
      table_inclusion,
      owner_exclusion,
      table_exclusion,
      case_mode;

      // $FF: synthetic method
      private static SelectTablePartitionsFilteredParameters[] $values() {
         return new SelectTablePartitionsFilteredParameters[]{owner_inclusion, table_inclusion, owner_exclusion, table_exclusion, case_mode};
      }
   }

   public static enum SelectTablesFilteredParameters {
      owner_inclusion,
      table_inclusion,
      owner_exclusion,
      table_exclusion,
      case_mode;

      // $FF: synthetic method
      private static SelectTablesFilteredParameters[] $values() {
         return new SelectTablesFilteredParameters[]{owner_inclusion, table_inclusion, owner_exclusion, table_exclusion, case_mode};
      }
   }

   public static enum SelectDictionaryPrimaryKeyColumnsFilteredParameters {
      owner_inclusion,
      table_inclusion,
      owner_exclusion,
      table_exclusion,
      case_mode;

      // $FF: synthetic method
      private static SelectDictionaryPrimaryKeyColumnsFilteredParameters[] $values() {
         return new SelectDictionaryPrimaryKeyColumnsFilteredParameters[]{owner_inclusion, table_inclusion, owner_exclusion, table_exclusion, case_mode};
      }
   }

   public static enum SelectDictionaryColumnsFilteredParameters {
      owner_inclusion,
      table_inclusion,
      owner_exclusion,
      table_exclusion,
      case_mode;

      // $FF: synthetic method
      private static SelectDictionaryColumnsFilteredParameters[] $values() {
         return new SelectDictionaryColumnsFilteredParameters[]{owner_inclusion, table_inclusion, owner_exclusion, table_exclusion, case_mode};
      }
   }

   public static enum GetInstantFromChangeParameters {
      change;

      // $FF: synthetic method
      private static GetInstantFromChangeParameters[] $values() {
         return new GetInstantFromChangeParameters[]{change};
      }
   }

   public static enum GetChangeFromInstantParameters {
      instant;

      // $FF: synthetic method
      private static GetChangeFromInstantParameters[] $values() {
         return new GetChangeFromInstantParameters[]{instant};
      }
   }

   public static enum GetLatencyParameters {
      thread;

      // $FF: synthetic method
      private static GetLatencyParameters[] $values() {
         return new GetLatencyParameters[]{thread};
      }
   }

   public static enum SetSessionNumericFormatParameters {
      format;

      // $FF: synthetic method
      private static SetSessionNumericFormatParameters[] $values() {
         return new SetSessionNumericFormatParameters[]{format};
      }
   }

   public static enum SetSessionZonedTimeStampFormatParameters {
      format;

      // $FF: synthetic method
      private static SetSessionZonedTimeStampFormatParameters[] $values() {
         return new SetSessionZonedTimeStampFormatParameters[]{format};
      }
   }

   public static enum SetSessionTimeStampFormatParameters {
      format;

      // $FF: synthetic method
      private static SetSessionTimeStampFormatParameters[] $values() {
         return new SetSessionTimeStampFormatParameters[]{format};
      }
   }

   public static enum SetSessionDateFormatParameters {
      format;

      // $FF: synthetic method
      private static SetSessionDateFormatParameters[] $values() {
         return new SetSessionDateFormatParameters[]{format};
      }
   }

   public static enum SetSessionZonedTimeFormatParameters {
      format;

      // $FF: synthetic method
      private static SetSessionZonedTimeFormatParameters[] $values() {
         return new SetSessionZonedTimeFormatParameters[]{format};
      }
   }

   public static enum SetSessionTimeFormatParameters {
      format;

      // $FF: synthetic method
      private static SetSessionTimeFormatParameters[] $values() {
         return new SetSessionTimeFormatParameters[]{format};
      }
   }

   public static enum SetSessionContainerParameters {
      container;

      // $FF: synthetic method
      private static SetSessionContainerParameters[] $values() {
         return new SetSessionContainerParameters[]{container};
      }
   }

   public static enum StatementParameters {
      scope;

      // $FF: synthetic method
      private static StatementParameters[] $values() {
         return new StatementParameters[]{scope};
      }
   }
}

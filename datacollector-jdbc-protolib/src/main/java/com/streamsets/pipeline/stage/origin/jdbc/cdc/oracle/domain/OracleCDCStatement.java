package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.domain;

import com.streamsets.pipeline.lib.properties.PropertiesBackedEnum;
import java.util.Properties;

public enum OracleCDCStatement implements PropertiesBackedEnum {
   SET_SESSION_CONTAINER("setSessionContainer"),
   SET_SESSION_TIMEZONE("setSessionTimeZone"),
   SET_SESSION_DATEFORMAT("setSessionDateFormat"),
   SET_SESSION_TIMESTAMP_FORMAT("setSessionTimeStampFormat"),
   SET_SESSION_ZONED_TIMESTAMP_FORMAT("setSessionZonedTimeStampFormat"),
   SET_SESSION_NUMERIC_FORMAT("setSessionNumericFormat"),
   SELECT_ALL_INSTANCES("selectAllInstances"),
   SELECT_CURRENT_INSTANCE("selectCurrentInstance"),
   SELECT_CURRENT_CONTAINER("selectCurrentContainer"),
   SELECT_CURRENT_CONTAINER_UID("SelectCurrentContainerUid"),
   SELECT_SESSION_CONTEXT("selectSessionContext"),
   SELECT_LOGS_FOR_RANGE_SCN("selectLogsForRangeScn"),
   SELECT_REDOLOGS_QUERY_RANGE_SCN("selectRedoLogsQueryRangeScn"),
   SELECT_REDOLOGS_QUERY_RANGE_DATETIME("selectRedoLogsQueryRangeDateTime"),
   SELECT_ALL_LOGMINER_LOG("selectAllLogMinerLog"),
   SELECT_ALL_BOUNDED_CURRENT_LOGS("selectAllBoundedCurrentLogs"),
   SELECT_COUNT_LOGMINER_CONTENTS("selectCountLogMinerContents"),
   SELECT_COUNT_TRANSIENT_ONLINE_LOGS("selectCountTransientOnlineLogs");

   private static final Properties properties = new Properties();
   private String property;
   private String value;

   public String statement() {
      return this.value();
   }

   private OracleCDCStatement(String property) {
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
      this.value = value;
   }

   // $FF: synthetic method
   private static OracleCDCStatement[] $values() {
      return new OracleCDCStatement[]{SET_SESSION_CONTAINER, SET_SESSION_TIMEZONE, SET_SESSION_DATEFORMAT, SET_SESSION_TIMESTAMP_FORMAT, SET_SESSION_ZONED_TIMESTAMP_FORMAT, SET_SESSION_NUMERIC_FORMAT, SELECT_ALL_INSTANCES, SELECT_CURRENT_INSTANCE, SELECT_CURRENT_CONTAINER, SELECT_CURRENT_CONTAINER_UID, SELECT_SESSION_CONTEXT, SELECT_LOGS_FOR_RANGE_SCN, SELECT_REDOLOGS_QUERY_RANGE_SCN, SELECT_REDOLOGS_QUERY_RANGE_DATETIME, SELECT_ALL_LOGMINER_LOG, SELECT_ALL_BOUNDED_CURRENT_LOGS, SELECT_COUNT_LOGMINER_CONTENTS, SELECT_COUNT_TRANSIENT_ONLINE_LOGS};
   }

   public static enum SelectRedoLogsFromListParameters {
      RESET_LOG_ID("resetLogsId"),
      CRITERIA("criteria");

      private String parameter;

      private SelectRedoLogsFromListParameters(String parameter) {
         this.parameter = parameter;
      }

      public String parameter() {
         return this.parameter;
      }

      // $FF: synthetic method
      private static SelectRedoLogsFromListParameters[] $values() {
         return new SelectRedoLogsFromListParameters[]{RESET_LOG_ID, CRITERIA};
      }
   }

   public static enum SelectRedoLogsQueryRangeDateTimeParameters {
      RESET_LOG_ID("resetLogsId"),
      DATE_TIME_FIRST("dateTimeFirst"),
      DATE_TIME_NEXT("dateTimeNext");

      private String parameter;

      private SelectRedoLogsQueryRangeDateTimeParameters(String parameter) {
         this.parameter = parameter;
      }

      public String parameter() {
         return this.parameter;
      }

      // $FF: synthetic method
      private static SelectRedoLogsQueryRangeDateTimeParameters[] $values() {
         return new SelectRedoLogsQueryRangeDateTimeParameters[]{RESET_LOG_ID, DATE_TIME_FIRST, DATE_TIME_NEXT};
      }
   }

   public static enum SelectRedoLogsQueryRangeScnParameters {
      RESET_LOG_ID("resetLogsId"),
      SCN_FIRST("scnFirst"),
      SCN_NEXT("scnNext");

      private String parameter;

      private SelectRedoLogsQueryRangeScnParameters(String parameter) {
         this.parameter = parameter;
      }

      public String parameter() {
         return this.parameter;
      }

      // $FF: synthetic method
      private static SelectRedoLogsQueryRangeScnParameters[] $values() {
         return new SelectRedoLogsQueryRangeScnParameters[]{RESET_LOG_ID, SCN_FIRST, SCN_NEXT};
      }
   }

   public static enum SetSessionNumericFormatParameters {
      FORMAT("format");

      private String parameter;

      private SetSessionNumericFormatParameters(String parameter) {
         this.parameter = parameter;
      }

      public String parameter() {
         return this.parameter;
      }

      // $FF: synthetic method
      private static SetSessionNumericFormatParameters[] $values() {
         return new SetSessionNumericFormatParameters[]{FORMAT};
      }
   }

   public static enum SetSessionZonedTimeStampFormatParameters {
      FORMAT("format");

      private String parameter;

      private SetSessionZonedTimeStampFormatParameters(String parameter) {
         this.parameter = parameter;
      }

      public String parameter() {
         return this.parameter;
      }

      // $FF: synthetic method
      private static SetSessionZonedTimeStampFormatParameters[] $values() {
         return new SetSessionZonedTimeStampFormatParameters[]{FORMAT};
      }
   }

   public static enum SetSessionTimeStampFormatParameters {
      FORMAT("format");

      private String parameter;

      private SetSessionTimeStampFormatParameters(String parameter) {
         this.parameter = parameter;
      }

      public String parameter() {
         return this.parameter;
      }

      // $FF: synthetic method
      private static SetSessionTimeStampFormatParameters[] $values() {
         return new SetSessionTimeStampFormatParameters[]{FORMAT};
      }
   }

   public static enum SetSessionDateFormatParameters {
      FORMAT("format");

      private String parameter;

      private SetSessionDateFormatParameters(String parameter) {
         this.parameter = parameter;
      }

      public String parameter() {
         return this.parameter;
      }

      // $FF: synthetic method
      private static SetSessionDateFormatParameters[] $values() {
         return new SetSessionDateFormatParameters[]{FORMAT};
      }
   }

   public static enum SetSessionContainerParameters {
      CONTAINER("container");

      private String parameter;

      private SetSessionContainerParameters(String parameter) {
         this.parameter = parameter;
      }

      public String parameter() {
         return this.parameter;
      }

      // $FF: synthetic method
      private static SetSessionContainerParameters[] $values() {
         return new SetSessionContainerParameters[]{CONTAINER};
      }
   }
}

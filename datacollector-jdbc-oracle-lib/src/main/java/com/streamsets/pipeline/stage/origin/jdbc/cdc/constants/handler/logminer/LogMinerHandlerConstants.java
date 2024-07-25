package com.streamsets.pipeline.stage.origin.jdbc.cdc.constants.handler.logminer;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector.DatabaseLanguage;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.oracle.DatabaseOperation;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public abstract class LogMinerHandlerConstants {
   public static final BigDecimal NO_INCARNATION = new BigDecimal(-1);
   public static final BigDecimal NO_CHANGE = new BigDecimal(-1);
   public static final LocalDateTime NO_INSTANT;
   public static final String TABLE_SIMPLE_CLAUSE = "(table_name)";
   public static final String OBJECT_SIMPLE_CLAUSE = "(data_obj#)";
   public static final String TABLE_COMPOUND_CLAUSE = "(seg_owner, table_name)";
   public static final String OBJECT_COMPOUND_CLAUSE = "(0, data_obj#)";
   public static final String TABLE_SIMPLE_CRITERIA_TEMPLATE = "('OBJ# %d')";
   public static final String OBJECT_SIMPLE_CRITERIA_TEMPLATE = "(%d)";
   public static final String TABLE_COMPOUND_CRITERIA_TEMPLATE = "('UNKNOWN', 'OBJ# %d')";
   public static final String OBJECT_COMPOUND_CRITERIA_TEMPLATE = "(0, %d)";
   public static final String TABLE_CRITERIA_DELIMITER = ", ";
   public static final List SCANNED_TABLE_OPERATIONS_WITH_LOB;
   public static final List SCANNED_TABLE_OPERATIONS_WITHOUT_LOB;
   public static final List SCANNED_OTHER_OPERATIONS;
   public static final int INITIAL_LOGMINER_CONTENTS_DDL_QUEUE_SIZE = 64;
   public static final int INITIAL_LOGMINER_CONTENTS_DML_QUEUE_SIZE = 64000;

   static {
      NO_INSTANT = LocalDateTime.MIN;
      SCANNED_TABLE_OPERATIONS_WITH_LOB = (List)Stream.of(DatabaseOperation.values()).filter((operation) -> {
         return operation.scan && operation.language == DatabaseLanguage.DML;
      }).map(DatabaseOperation::getCode).collect(Collectors.toList());
      SCANNED_TABLE_OPERATIONS_WITHOUT_LOB = (List)Stream.of(DatabaseOperation.values()).filter((operation) -> {
         return operation.scan && !operation.isLobOp && operation.language == DatabaseLanguage.DML;
      }).map(DatabaseOperation::getCode).collect(Collectors.toList());
      SCANNED_OTHER_OPERATIONS = (List)Stream.of(DatabaseOperation.values()).filter((operation) -> {
         return operation.scan && operation.language != DatabaseLanguage.DML;
      }).map(DatabaseOperation::getCode).collect(Collectors.toList());
   }
}

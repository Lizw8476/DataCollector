package com.streamsets.pipeline.stage.origin.jdbc.cdc.model.oracle;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector.DatabaseLanguage;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.parser.parboiled.SQLParser;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;

public enum DatabaseOperation {
   INTERNAL("INTERNAL", (short)0, DatabaseLanguage.SYS, null, false, false, "Change was caused by internal operations initiated by the database"),
   INSERT("INSERT", (short)1, DatabaseLanguage.DML, SQLParser::Insert, true, false, "Change was caused by an insert statement"),
   DELETE("DELETE", (short)2, DatabaseLanguage.DML, SQLParser::Delete, true, false, "Change was caused by a delete statement"),
   UPDATE("UPDATE", (short)3, DatabaseLanguage.DML, SQLParser::Update, true, false, "Change was caused by an update statement"),
   DDL("DDL", (short)5, DatabaseLanguage.DDL, null, true, false, "Change was caused by a DDL statement"),
   START("START", (short)6, DatabaseLanguage.TCL, null, true, false, "Change was caused by the start of a transaction"),
   COMMIT("COMMIT", (short)7, DatabaseLanguage.TCL, null, true, false, "Change was caused by the commit of a transaction"),
   SEL_LOB_LOCATOR("SEL_LOB_LOCATOR", (short)9, DatabaseLanguage.DML, null, false, true, "Operation was a SELECT statement that returned a LOB locator"),
   LOB_WRITE("LOB_WRITE", (short)10, DatabaseLanguage.DML, SQLParser::LobOperation, true, true, "Change was caused by an invocation of DBMS_LOB.WRITE"),
   LOB_TRIM("LOB_TRIM", (short)11, DatabaseLanguage.DML, SQLParser::LobOperation, true, true, "Change was caused by an invocation of DBMS_LOB.TRIM"),
   SELECT_FOR_UPDATE("SELECT_FOR_UPDATE", (short)25, DatabaseLanguage.DML, null, false, false, "Operation was a SELECT FOR UPDATE statement"),
   LOB_ERASE("LOB_ERASE", (short)29, DatabaseLanguage.DML, SQLParser::LobOperation, true, true, "Change was caused by an invocation of DBMS_LOB.ERASE"),
   MISSING_SCN("MISSING_SCN", (short)34, DatabaseLanguage.SYS, null, true, false, "LogMiner encountered a gap in the redo records. This is most likely because not all redo logs were registered with LogMiner."),
   ROLLBACK("ROLLBACK", (short)36, DatabaseLanguage.TCL, null, true, false, "Change was caused by a full rollback of a transaction"),
   XML_DOC_BEGIN("XML DOC BEGIN", (short)68, DatabaseLanguage.DML, null, false, false, "Beginning of a change to an XMLType column or table"),
   XML_DOC_WRITE("XML DOC WRITE", (short)70, DatabaseLanguage.DML, null, false, false, "Data for an XML document"),
   XML_DOC_END("XML DOC END", (short)71, DatabaseLanguage.DML, null, false, false, "End of the Data for an XML document"),
   UNSUPPORTED("UNSUPPORTED", (short)255, DatabaseLanguage.SYS, null, false, false, "Change was caused by operations not currently supported by LogMiner (for example, changes made to nested tables)");

   public static final Short TRUNCATE_CODE = 512;
   public static final String TRUNCATE_NAME = "TRUNCATE";
   public final String name;
   public final short code;
   public final DatabaseLanguage language;
   public final Function rule;
   public final boolean scan;
   public final boolean isLobOp;
   public final String meaning;
   public static DatabaseOperation[] operations;

   private DatabaseOperation(String name, short code, DatabaseLanguage language, Function rule, boolean scan, boolean isLobOp, String meaning) {
      this.name = name;
      this.code = code;
      this.language = language;
      this.rule = rule;
      this.scan = scan;
      this.isLobOp = isLobOp;
      this.meaning = meaning;
   }

   public String getName() {
      return this.name;
   }

   public short getCode() {
      return this.code;
   }

   public String getMeaning() {
      return this.meaning;
   }

   public static boolean cud(Short operationCode) {
      return operationCode == 1 || operationCode == 2 || operationCode == 3;
   }

   public static boolean lobop(Short operationCode) {
      return operationCode == 10 || operationCode == 29 || operationCode == 11 || operationCode == 9;
   }

   public static final boolean tracked(Short operationCode, boolean trackLobs) {
      return operationCode == 5 || operationCode == 1 || operationCode == 2 || operationCode == 3 || operationCode == 6 || operationCode == 7 || operationCode == 36 || lobop(operationCode) && trackLobs;
   }

   // $FF: synthetic method
   private static DatabaseOperation[] $values() {
      return new DatabaseOperation[]{INTERNAL, INSERT, DELETE, UPDATE, DDL, START, COMMIT, SEL_LOB_LOCATOR, LOB_WRITE, LOB_TRIM, SELECT_FOR_UPDATE, LOB_ERASE, MISSING_SCN, ROLLBACK, XML_DOC_BEGIN, XML_DOC_WRITE, XML_DOC_END, UNSUPPORTED};
   }

   static {
      AtomicInteger max = new AtomicInteger(0);
      Arrays.stream(values()).forEach((operation) -> {
         if (operation.getCode() > max.get()) {
            max.getAndSet(operation.getCode());
         }

      });
      operations = new DatabaseOperation[max.incrementAndGet()];
      Arrays.stream(values()).forEach((operation) -> {
         operations[operation.code] = operation;
      });
   }

   public static class Code {
      public static final short INTERNAL = 0;
      public static final short INSERT = 1;
      public static final short DELETE = 2;
      public static final short UPDATE = 3;
      public static final short DDL = 5;
      public static final short START = 6;
      public static final short COMMIT = 7;
      public static final short SET_LOB_LOCATOR = 9;
      public static final short LOB_WRITE = 10;
      public static final short LOB_TRIM = 11;
      public static final short SELECT_FOR_UPDATE = 25;
      public static final short LOB_ERASE = 29;
      public static final short MISSING_SCN = 34;
      public static final short ROLLBACK = 36;
      public static final short XML_DOC_BEGIN = 68;
      public static final short XML_DOC_WRITE = 70;
      public static final short XML_DOC_END = 71;
      public static final short UNSUPPORTED = 255;
   }
}

package com.streamsets.pipeline.lib.jdbc;

import com.google.common.collect.ArrayListMultimap;
import com.google.common.collect.Multimap;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.lib.el.RecordEL;
import java.util.Iterator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SchemaTableClassifier {
   private static final Logger LOG = LoggerFactory.getLogger(SchemaAndTable.class);
   private boolean dynamicSchemaName;
   private ELEval schemaNameEval;
   private ELVars schemaNameVars;
   private String schemaNameExpr;
   private boolean dynamicTableName;
   private ELEval tableNameEval;
   private ELVars tableNameVars;
   private String tableNameExpr;

   public SchemaTableClassifier(String schemaNameExpr, String tableNameExpr, Stage.Context context) {
      this.schemaNameExpr = schemaNameExpr;
      this.tableNameExpr = tableNameExpr;
      JdbcUtil jdbcUtil = UtilsProvider.getJdbcUtil();
      this.dynamicSchemaName = jdbcUtil.isElString(schemaNameExpr);
      this.dynamicTableName = jdbcUtil.isElString(tableNameExpr);
      if (this.dynamicSchemaName) {
         this.schemaNameVars = context.createELVars();
         this.schemaNameEval = context.createELEval("schema");
      }

      if (this.dynamicTableName) {
         this.tableNameVars = context.createELVars();
         this.tableNameEval = context.createELEval("tableNameTemplate");
      }

   }

   public Multimap classify(Batch batch) throws OnRecordErrorException {
      Multimap partitions = ArrayListMultimap.create();
      Iterator batchIterator = batch.getRecords();

      while(batchIterator.hasNext()) {
         Record record = (Record)batchIterator.next();
         String schemaName = this.schemaNameExpr;
         String tableName = this.tableNameExpr;
         if (this.dynamicSchemaName) {
            try {
               RecordEL.setRecordInContext(this.schemaNameVars, record);
               schemaName = (String)this.schemaNameEval.eval(this.schemaNameVars, this.schemaNameExpr, String.class);
               LOG.debug("Expression '{}' is evaluated to '{}' : ", this.schemaNameExpr, schemaName);
            } catch (ELEvalException var8) {
               LOG.error("Failed to evaluate expression '{}' : ", new Object[]{this.schemaNameExpr, var8.toString(), var8});
               throw new OnRecordErrorException(record, var8.getErrorCode(), var8.getParams());
            }
         }

         if (this.dynamicTableName) {
            try {
               RecordEL.setRecordInContext(this.tableNameVars, record);
               tableName = (String)this.tableNameEval.eval(this.tableNameVars, this.tableNameExpr, String.class);
               LOG.debug("Expression '{}' is evaluated to '{}' : ", this.tableNameExpr, tableName);
            } catch (ELEvalException var9) {
               LOG.error("Failed to evaluate expression '{}' : ", new Object[]{this.tableNameExpr, var9.toString(), var9});
               throw new OnRecordErrorException(record, var9.getErrorCode(), var9.getParams());
            }
         }

         SchemaAndTable partitionKey = new SchemaAndTable(schemaName, tableName);
         partitions.put(partitionKey, record);
      }

      return partitions;
   }
}

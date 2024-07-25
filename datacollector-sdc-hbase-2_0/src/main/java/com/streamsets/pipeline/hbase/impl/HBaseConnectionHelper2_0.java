package com.streamsets.pipeline.hbase.impl;

import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.hbase.api.common.Errors;
import com.streamsets.pipeline.hbase.api.common.producer.HBaseColumn;
import com.streamsets.pipeline.hbase.api.impl.AbstractHBaseConnectionHelper;
import java.util.List;
import org.apache.hadoop.hbase.HTableDescriptor;
import org.apache.hadoop.hbase.TableName;
import org.apache.hadoop.hbase.client.Admin;
import org.apache.hadoop.hbase.client.Connection;
import org.apache.hadoop.hbase.client.ConnectionFactory;
import org.apache.hadoop.hbase.util.Bytes;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class HBaseConnectionHelper2_0 extends AbstractHBaseConnectionHelper {
   private static final Logger LOG = LoggerFactory.getLogger(HBaseConnectionHelper2_0.class);

   public HTableDescriptor checkConnectionAndTableExistence(List issues, Stage.Context context, String hbaseName, String tableName) {
      LOG.debug("Validating connection to hbase cluster and whether table " + tableName + " exists and is enabled");
      HTableDescriptor hTableDescriptor = null;

      try {
         Connection connection = ConnectionFactory.createConnection(hbaseConfiguration);

         try {
            Admin hbaseAdmin = connection.getAdmin();

            try {
               if (!hbaseAdmin.tableExists(TableName.valueOf(tableName))) {
                  issues.add(context.createConfigIssue(hbaseName, "tableName", Errors.HBASE_07, new Object[]{tableName}));
               } else if (!hbaseAdmin.isTableEnabled(TableName.valueOf(tableName))) {
                  issues.add(context.createConfigIssue(hbaseName, "tableName", Errors.HBASE_08, new Object[]{tableName}));
               } else {
                  hTableDescriptor = hbaseAdmin.getTableDescriptor(TableName.valueOf(tableName));
               }
            } catch (Throwable var12) {
               if (hbaseAdmin != null) {
                  try {
                     hbaseAdmin.close();
                  } catch (Throwable var11) {
                     var12.addSuppressed(var11);
                  }
               }

               throw var12;
            }

            if (hbaseAdmin != null) {
               hbaseAdmin.close();
            }
         } catch (Throwable var13) {
            if (connection != null) {
               try {
                  connection.close();
               } catch (Throwable var10) {
                  var13.addSuppressed(var10);
               }
            }

            throw var13;
         }

         if (connection != null) {
            connection.close();
         }
      } catch (Exception var14) {
         LOG.warn("Received exception while connecting to cluster: ", var14);
         issues.add(context.createConfigIssue(hbaseName, null, Errors.HBASE_06, new Object[]{var14.toString(), var14}));
      }

      return hTableDescriptor;
   }

   public HBaseColumn getColumn(String column) {
      HBaseColumn result = new HBaseColumn();
      if (column.contains(":")) {
         String[] parts = column.split(":", 2);
         if (parts.length == 2) {
            result.setCf(Bytes.toBytes(parts[0]));
            result.setQualifier(Bytes.toBytes(parts[1]));
         }
      }

      return result;
   }
}
